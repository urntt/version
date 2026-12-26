package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.client.sounds.SoundEventListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Courses for the block shape features, each in its own spot east of {@code base}, the block the player's feet were in
 * on flat ground. The shapes are read the way the game reads them: with the player as the collision context, on the
 * client and on the server.
 */
@SuppressWarnings("UnstableApiUsage")
final class BlockScenarios {
	private static final float EAST = -90.0F;
	/** Ticks to walk or settle for, and to walk into a ladder, while climbing less than the column's height. */
	private static final int WALK_TICKS = 20;
	private static final int LADDER_TICKS = 10;
	/** Half a player's width. */
	private static final double HALF_WIDTH = 0.3;
	/** Ticks for a packet to reach the other side and its answer to come back. */
	private static final int SETTLE_TICKS = 5;
	/** The levels of Mining Fatigue measured, I to VI: two past 1.7.10's last level that lets the player break blocks. */
	static final int FATIGUE_LEVELS = 6;
	/**
	 * How high up a block's side the slab course clicks: above the middle, which puts a slab in the top half, but in the
	 * sixteenth that starts at the middle.
	 */
	private static final double CLICK_HEIGHT = 0.53;
	/** A sound played after what a test listens to: the client hears it after every sound the server sent before it. */
	private static final Identifier MARKER = SoundEvents.NOTE_BLOCK_BELL.value().location();

	private BlockScenarios() {
	}

	/**
	 * The player, two blocks west of grass, uses a water bucket and looks through the middle of the grass at the ground 0.4
	 * blocks behind it, once on the server and once on the client.
	 *
	 * @return how far east of the grass the water is, on the server and on the client
	 */
	static String pourOnGrass(final ClientGameTestContext context, final TestServerContext server, final BlockPos grass) {
		fill(server, grass, grass, "minecraft:short_grass");
		teleport(context, server, Vec3.atBottomCenterOf(grass.west(2)), EAST);
		context.waitFor(client -> client.level.getBlockState(grass).is(Blocks.SHORT_GRASS));
		String onServer = server.computeOnServer(minecraft -> poured(minecraft.overworld(),
				minecraft.getPlayerList().getPlayers().getFirst(), grass));
		context.waitTicks(SETTLE_TICKS);
		return onServer + " " + context.computeOnClient(client -> poured(client.level, client.player, grass));
	}

	private static String poured(final Level level, final Player player, final BlockPos grass) {
		float pitch = player.getXRot();
		player.setXRot((float) Math.toDegrees(Math.atan2(player.getEyeHeight(), 2.9)));
		new ItemStack(Items.WATER_BUCKET).use(level, player, InteractionHand.OFF_HAND);
		player.setXRot(pitch);
		String found = "nowhere";
		for (int x = -2; x <= 3; x++) {
			BlockPos pos = grass.east(x);
			if (level.getBlockState(pos).is(Blocks.WATER)) {
				found = Integer.toString(x);
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
		return found;
	}

	/** A block's collision on the client and on the server, and its outline on the client. */
	record Shapes(VoxelShape clientCollision, VoxelShape serverCollision, VoxelShape clientOutline) {
	}

	/** Places {@code block}, a block state such as {@code minecraft:ladder[facing=west]}, at {@code pos} and reads its shapes. */
	static Shapes place(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos,
			final String block) {
		fill(server, pos, pos, block);
		context.waitFor(client -> !client.level.getBlockState(pos).isAir());
		context.waitTicks(2);
		return read(context, server, pos);
	}

	/** Reads the shapes of the block at {@code pos}, with the player as the context. */
	static Shapes read(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos) {
		VoxelShape[] client = context.computeOnClient(minecraft -> {
			BlockState state = minecraft.level.getBlockState(pos);
			CollisionContext with = CollisionContext.of(minecraft.player);
			return new VoxelShape[] {state.getCollisionShape(minecraft.level, pos, with), state.getShape(minecraft.level, pos, with)};
		});
		VoxelShape onServer = server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Player player = minecraft.getPlayerList().getPlayers().getFirst();
			return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(player));
		});
		return new Shapes(client[0], onServer, client[1]);
	}

	/** The collision of the block at {@code pos} on the client, with the player as the context. */
	static VoxelShape clientCollision(final ClientGameTestContext context, final BlockPos pos) {
		return context.computeOnClient(client -> client.level.getBlockState(pos).getCollisionShape(client.level, pos,
				CollisionContext.of(client.player)));
	}

	/** The collision of the block at {@code pos} for a boat summoned beside it on the server. */
	static VoxelShape forBoat(final TestServerContext server, final BlockPos pos) {
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:oak_boat %d %d %d", pos.getX() + 3, pos.getY() + 2,
				pos.getZ()));
		try {
			return server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				Entity boat = level.getEntitiesOfClass(AbstractBoat.class, new AABB(pos).inflate(6.0)).getFirst();
				return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(boat));
			});
		} finally {
			server.runCommand("kill @e[type=minecraft:oak_boat]");
		}
	}

	/** A spot cleared from the ground up, {@code index} spots east of the first, along a row south of the start. */
	static BlockPos spot(final TestServerContext server, final BlockPos base, final int index) {
		BlockPos spot = base.offset(4 + 5 * index, 0, 6);
		fill(server, spot.offset(-2, 0, -2), spot.offset(2, 3, 2), "minecraft:air");
		return spot;
	}

	/**
	 * A column of ladders on a stone wall to their east: the player walks into the lowest for half a second, climbing as
	 * it does.
	 *
	 * @return how far the east side of the player's box got into the ladder's block
	 */
	static double intoLadder(final ClientGameTestContext context, final TestServerContext server, final BlockPos ladder) {
		teleport(context, server, Vec3.atBottomCenterOf(ladder), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(LADDER_TICKS);
		double reached = context.computeOnClient(client -> client.player.getBoundingBox().maxX) - ladder.getX();
		context.getInput().releaseKey(options -> options.keyUp);
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %d %.1f %.1f 0", ladder.getX() - 1.5, ladder.getY(),
				ladder.getZ() + 0.5, EAST));
		context.waitFor(client -> client.player.onGround() && client.player.getX() < ladder.getX() - 1.0);
		return reached;
	}

	/**
	 * A block the player can stand on or in, such as farmland or a cauldron: the player is placed a little above its
	 * center and lands.
	 *
	 * @return the height of the player's feet above the block's bottom
	 */
	static double standingHeight(final ClientGameTestContext context, final TestServerContext server, final BlockPos block) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f 0", block.getX() + 0.5, block.getY() + 1.2,
				block.getZ() + 0.5, EAST));
		context.waitFor(client -> client.player.onGround()
				&& Math.abs(client.player.getX() - (block.getX() + 0.5)) < 1.0E-3);
		context.waitTicks(WALK_TICKS);
		double height = context.computeOnClient(client -> client.player.getY()) - block.getY();
		teleport(context, server, Vec3.atBottomCenterOf(block.west(2)), EAST);
		return height;
	}

	/** The shape {@code block} has with the current rules, as the game builds it without a level. */
	static VoxelShape currentShape(final ClientGameTestContext context, final String block) {
		return context.computeOnClient(client -> parse(block).getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
	}

	private static BlockState parse(final String block) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, block, false).blockState();
		} catch (CommandSyntaxException error) {
			throw new IllegalArgumentException(block, error);
		}
	}

	/**
	 * A glass pane that connects to nothing: the player walks east past it for a second, with the box clear of the post
	 * in the middle but over the half of the block on the south.
	 *
	 * @return how far east of the pane's block the player's center got
	 */
	static double pastLonePane(final ClientGameTestContext context, final TestServerContext server, final BlockPos pane) {
		teleport(context, server, new Vec3(pane.getX() - 1.5, pane.getY(), pane.getZ() + 0.6 + HALF_WIDTH), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(WALK_TICKS);
		double reached = context.computeOnClient(client -> client.player.getX()) - pane.getX();
		context.getInput().releaseKey(options -> options.keyUp);
		teleport(context, server, Vec3.atBottomCenterOf(pane.west(2)), EAST);
		return reached;
	}

	/** The speeds at which the player breaks stone by hand with each level of Mining Fatigue, on the client and the server. */
	record Fatigue(float[] client, float[] server) {
	}

	/** Measures the speeds of breaking stone by hand, standing at {@code spot}, with Mining Fatigue I to VI. */
	static Fatigue fatigued(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		float[] client = new float[FATIGUE_LEVELS];
		float[] onServer = new float[FATIGUE_LEVELS];
		BlockState stone = Blocks.STONE.defaultBlockState();
		for (int amplifier = 0; amplifier < FATIGUE_LEVELS; amplifier++) {
			// A stronger effect replaces the weaker one.
			server.runCommand("effect give @a minecraft:mining_fatigue 60 " + amplifier + " true");
			int level = amplifier;
			context.waitFor(minecraft -> {
				MobEffectInstance effect = minecraft.player.getEffect(MobEffects.MINING_FATIGUE);
				return effect != null && effect.getAmplifier() == level;
			});
			client[amplifier] = context.computeOnClient(minecraft -> minecraft.player.getDestroySpeed(stone));
			onServer[amplifier] = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).getDestroySpeed(stone));
		}
		server.runCommand("effect clear @a minecraft:mining_fatigue");
		context.waitFor(minecraft -> !minecraft.player.hasEffect(MobEffects.MINING_FATIGUE));
		return new Fatigue(client, onServer);
	}

	/** The half a slab went to on the server and, once the server's block arrived, on the client. */
	record Slab(SlabType server, SlabType client) {
	}

	/**
	 * A stone block at {@code spot}, and the player two blocks west of it with stone slabs: the client uses a slab on the
	 * east side of the block, {@link #CLICK_HEIGHT} up it, as a click there does.
	 */
	static Slab slabOnSide(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		BlockPos slab = spot.east();
		fill(server, spot, spot, "minecraft:stone");
		fill(server, slab, slab, "minecraft:air");
		teleport(context, server, Vec3.atBottomCenterOf(spot.west(2)), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:stone_slab");
		context.waitFor(minecraft -> minecraft.player.getMainHandItem().is(Items.STONE_SLAB)
				&& minecraft.level.getBlockState(slab).isAir());
		context.runOnClient(minecraft -> minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
				new BlockHitResult(new Vec3(spot.getX() + 1.0, spot.getY() + CLICK_HEIGHT, spot.getZ() + 0.5), Direction.EAST,
						spot, false)));
		// Within a few ticks the server handles the click, and its block replaces the client's prediction.
		context.waitTicks(SETTLE_TICKS);
		SlabType onServer = server.computeOnServer(minecraft -> {
			BlockState state = minecraft.overworld().getBlockState(slab);
			return state.is(Blocks.STONE_SLAB) ? state.getValue(SlabBlock.TYPE) : null;
		});
		SlabType client = context.computeOnClient(minecraft -> {
			BlockState state = minecraft.level.getBlockState(slab);
			return state.is(Blocks.STONE_SLAB) ? state.getValue(SlabBlock.TYPE) : null;
		});
		fill(server, slab, slab, "minecraft:air");
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return new Slab(onServer, client);
	}

	/**
	 * Records the sounds the client plays while {@code action} runs, through the listeners the sound engine tells about
	 * every sound it plays, until a marker sound the server sends afterwards arrives.
	 *
	 * @return the ids of the sounds played, without the marker
	 */
	static Set<Identifier> soundsDuring(final ClientGameTestContext context, final TestServerContext server,
			final Runnable action) {
		Set<Identifier> heard = ConcurrentHashMap.newKeySet();
		SoundEventListener listener = (sound, events, range, loaded) -> heard.add(sound.getIdentifier());
		context.runOnClient(minecraft -> minecraft.getSoundManager().addListener(listener));
		try {
			action.run();
			server.runCommand("execute at @p run playsound " + MARKER + " master @p ~ ~ ~");
			context.waitFor(minecraft -> heard.contains(MARKER));
		} finally {
			context.runOnClient(minecraft -> minecraft.getSoundManager().removeListener(listener));
		}
		heard.remove(MARKER);
		return Set.copyOf(heard);
	}

	/** Whether the block broke and the arm swung while the player held attack on it during an item's use. */
	record UseAndMine(boolean broken, boolean swung) {
	}

	/**
	 * Dirt at eye level two blocks east of {@code spot}, and the player at {@code spot} facing it with a shield: the
	 * player raises the shield and then holds attack on the dirt for {@code ticks} ticks, which by hand breaks dirt in
	 * 15 ticks.
	 */
	static UseAndMine useAndMine(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final int ticks) {
		BlockPos dirt = spot.offset(2, 1, 0);
		fill(server, dirt, dirt, "minecraft:dirt");
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:shield");
		context.waitFor(client -> !client.level.getBlockState(dirt).isAir() && client.hitResult instanceof BlockHitResult hit
				&& hit.getBlockPos().equals(dirt));
		context.getInput().holdKey(options -> options.keyUse);
		context.waitFor(client -> client.player.isUsingItem());
		context.waitTicks(SETTLE_TICKS);
		context.getInput().holdKey(options -> options.keyAttack);
		boolean swung = false;
		for (int tick = 0; tick < ticks; tick++) {
			context.waitTick();
			swung |= context.computeOnClient(client -> client.player.getCurrentSwing() != null && client.player.isUsingItem());
		}
		context.getInput().releaseKey(options -> options.keyAttack);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitFor(client -> !client.player.isUsingItem());
		context.waitTicks(SETTLE_TICKS);
		boolean broken = server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(dirt).isAir());
		fill(server, dirt, dirt, "minecraft:air");
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return new UseAndMine(broken, swung);
	}

	/** Whether the player used an item while mining, and whether the block was still being broken and the arm swung then. */
	record MineAndUse(boolean using, boolean destroying, boolean swung) {
	}

	/**
	 * Obsidian at eye level two blocks east of {@code spot}, which takes far longer to break than this, and the player at
	 * {@code spot} facing it with a shield: the player holds attack on the obsidian and then also the use key.
	 */
	static MineAndUse mineAndUse(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		BlockPos obsidian = spot.offset(2, 1, 0);
		fill(server, obsidian, obsidian, "minecraft:obsidian");
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:shield");
		context.waitFor(client -> !client.level.getBlockState(obsidian).isAir()
				&& client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(obsidian));
		context.getInput().holdKey(options -> options.keyAttack);
		context.waitFor(client -> client.gameMode.isDestroying());
		context.waitTicks(SETTLE_TICKS);
		context.getInput().holdKey(options -> options.keyUse);
		boolean using = false;
		boolean destroying = false;
		boolean swung = false;
		// Longer than a swing, so that a swing seen at the end started during the item's use.
		for (int tick = 0; tick < 4 * SETTLE_TICKS; tick++) {
			context.waitTick();
			using = context.computeOnClient(client -> client.player.isUsingItem());
			destroying = context.computeOnClient(client -> client.gameMode.isDestroying());
			swung = context.computeOnClient(client -> client.player.getCurrentSwing() != null);
		}
		context.getInput().releaseKey(options -> options.keyAttack);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitFor(client -> !client.player.isUsingItem() && !client.gameMode.isDestroying());
		context.waitTicks(SETTLE_TICKS);
		fill(server, obsidian, obsidian, "minecraft:air");
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return new MineAndUse(using, destroying, swung);
	}
}
