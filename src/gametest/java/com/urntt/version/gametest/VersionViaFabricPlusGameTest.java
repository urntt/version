package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.APEX_1_8_9;
import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkApex;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.clientVersion;
import static com.urntt.version.gametest.TestSupport.configure;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.client.Scene;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * With ViaFabricPlus installed, connects to Mojang's 1.8.9 server through it: the server suggests the 1.8.9 preset, the
 * features ViaFabricPlus emulates are left to it and still behave like 1.8.9, once and not twice, and the others follow
 * the suggestion. It also sets ViaFabricPlus to older and newer versions, to see what the mod takes their servers for.
 * Without ViaFabricPlus, it only checks that no server counts as an old one.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionViaFabricPlusGameTest implements FabricClientGameTest {
	/** Ticks to log in and to load the world, and for a command to reach the server and its effect the client. */
	private static final int LOGIN_TICKS = 600;
	private static final int COMMAND_TICKS = 10;
	private static final int SETTLE_TICKS = 5;
	private static final float EAST = -90.0F;

	@Override
	public void runTest(final ClientGameTestContext context) {
		boolean installed = FabricLoader.getInstance().isModLoaded(ViaFabricPlusBridge.MOD_ID);
		check(ViaFabricPlusBridge.isAvailable() == installed,
				"the integration should be registered exactly while ViaFabricPlus is installed, which is " + installed);
		check(ViaFabricPlusBridge.TARGET.legacyVersion().isEmpty(), "without a connection no server counts as an old one");
		if (!installed) {
			LOGGER.info("ViaFabricPlus is not installed, so there is no old server to test");
			return;
		}

		checkTargets(context);
		TestSupport.resetConfig(context);
		try (LegacyServer server = LegacyServer.start()) {
			context.runOnClient(client -> ViaFabricPlusConnection.connect(client, server.address()));
			try {
				// A player who arrives before the ground sinks into it for a moment, until the server puts them back.
				context.waitFor(client -> client.player != null && client.gui.screen() == null && client.player.onGround()
						&& client.level.getBlockState(client.player.blockPosition()).isAir(), LOGIN_TICKS);
			} catch (AssertionError e) {
				throw new AssertionError("the client should join the 1.8.9 server, which printed " + server.output(), e);
			}
			server.runCommand("gamerule randomTickSpeed 0");
			server.runCommand("gamerule doDaylightCycle false");
			BlockPos base = TestSupport.feet(context);

			checkSuggestions(context);
			checkMovement(context);
			checkOwnSneakOffset(context);
			checkSwings(context, server);
			checkShapes(context, server, base);
			checkOutlines(context, server, base);
			checkCombat(context, server);
			checkCreativeReach(context, server, base);
			context.takeScreenshot("version-1.8.9-server");

			context.runOnClient(client -> {
				client.level.disconnect(Component.literal("Test finished"));
				client.disconnectWithSavingScreen();
			});
			context.waitFor(client -> client.level == null);
			context.setScreen(TitleScreen::new);
			// ViaFabricPlus goes back to its former target when the connection closes.
			context.waitFor(client -> ViaFabricPlusBridge.TARGET.legacyVersion().isEmpty());
			check(context.computeOnClient(client -> VersionClient.controller().suggestions().isEmpty()),
					"leaving the old server should forget its suggestions");
		}
		TestSupport.resetConfig(context);
	}

	/**
	 * Servers older than 1.8 count as 1.7.10 servers. ViaFabricPlus moves mobs as 1.7.10 did only for them, and lets
	 * entities follow the newest position as 1.8.9 did for every version before 26.3.
	 */
	private static void checkTargets(final ClientGameTestContext context) {
		List<ViaFabricPlusConnection.Treatment> treatments = context.computeOnClient(client ->
				ViaFabricPlusConnection.treatments(List.of(Features.MOB_MOTION, Features.ENTITY_LERP, Features.TARGET_BEHIND)));
		LOGGER.info("What servers of older versions count as, and what is left to ViaFabricPlus there: {}", treatments);
		List<Optional<GameVersion>> versions = treatments.stream().map(ViaFabricPlusConnection.Treatment::legacyVersion).toList();
		check(versions.equals(List.of(Optional.of(GameVersion.V1_7_10), Optional.of(GameVersion.V1_7_10),
				Optional.of(GameVersion.V1_8_9), Optional.empty())), "servers of 1.7.2, 1.7.10, 1.8.x, and 1.9 should count as "
				+ "1.7.10, 1.7.10, 1.8.9, and no old server, but count as " + versions);
		List<String> both = List.of(Features.MOB_MOTION.id(), Features.ENTITY_LERP.id());
		List<String> one = List.of(Features.ENTITY_LERP.id());
		check(treatments.stream().map(ViaFabricPlusConnection.Treatment::emulated).toList().equals(List.of(both, both, one, one)),
				"the movement of mobs should be left to ViaFabricPlus up to 1.7.10, and that of others up to 1.9, but got "
						+ treatments);
	}

	/** The old server suggests the 1.8.9 preset, whatever the multiplayer mode says. */
	private static void checkSuggestions(final ClientGameTestContext context) {
		Scene scene = context.computeOnClient(client -> VersionClient.controller().scene());
		check(scene instanceof Scene.Multiplayer, "the 1.8.9 server should count as multiplayer, got " + scene);
		Optional<GameVersion> legacy = context.computeOnClient(client -> ViaFabricPlusBridge.TARGET.legacyVersion());
		Optional<Choices> suggestions = context.computeOnClient(client -> VersionClient.controller().suggestions());
		LOGGER.info("On a 1.8.9 server through ViaFabricPlus, its version is {} and it suggests {}", legacy, suggestions);
		check(legacy.equals(Optional.of(GameVersion.V1_8_9)), "the server should count as a 1.8.9 server, was " + legacy);
		check(suggestions.equals(Optional.of(Choices.preset(GameVersion.V1_8_9))),
				"the server should suggest the 1.8.9 preset, was " + suggestions);
		check(!context.computeOnClient(client -> VersionClient.controller().isLimited()),
				"the multiplayer mode should not limit a server that suggests its version");
	}

	/** Features ViaFabricPlus emulates: the mod applies the current release, and the player still moves like in 1.8.9. */
	private static void checkMovement(final ClientGameTestContext context) {
		checkLeftToViaFabricPlus(context, Features.VELOCITY_CUTOFF);
		checkApex(context, APEX_1_8_9, "on a 1.8.9 server, with the cutoff left to ViaFabricPlus");

		checkLeftToViaFabricPlus(context, Features.SNEAK_EYE);
		checkLeftToViaFabricPlus(context, Features.SNEAK_BOX);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		PoseScenarios.Side sneaking = context.computeOnClient(client -> PoseScenarios.Side.of(client.player));
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		LOGGER.info("Sneaking on a 1.8.9 server, with the box and the eyes left to ViaFabricPlus: {}", sneaking);
		checkClose(sneaking.height(), 1.8F, "the height of the sneaking box on a 1.8.9 server");
		checkClose(sneaking.eyes(), 1.54F, "the height of the sneaking eyes on a 1.8.9 server");

		checkLeftToViaFabricPlus(context, Features.SNEAK_SLOWDOWN);
		List<Double> inputs = PoseScenarios.sneakWhileWalking(context);
		context.waitTicks(SETTLE_TICKS);
		LOGGER.info("The input left in the ticks after pressing sneak and after letting go, on a 1.8.9 server: {}", inputs);
		check(inputs.get(0) < 0.5 && inputs.get(1) < 0.5 && inputs.get(2) > 0.9 && inputs.get(3) > 0.9,
				"on a 1.8.9 server the player should be slow exactly while sneak is held, but the inputs were " + inputs);
	}

	/**
	 * A display feature ViaFabricPlus emulates, with the player's own choice at 1.8.9: the player's own body stays where
	 * 1.8.9 drew it. If the mod raised it as well, it would be drawn 0.125 blocks too high.
	 */
	private static void checkOwnSneakOffset(final ClientGameTestContext context) {
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.V1_8_9);
		checkLeftToViaFabricPlus(context, Features.OWN_SNEAK_OFFSET);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitFor(client -> client.player.isCrouching());
		double offset = AnimationScenarios.renderOffsetY(context, -1);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.CURRENT);
		LOGGER.info("Vertical render offset of the player's own sneaking body on a 1.8.9 server: {}", offset);
		checkClose(offset, 0.0, "the offset of the player's own sneaking body, applied by ViaFabricPlus alone");
	}

	/**
	 * Swings ViaFabricPlus leaves out like 1.8.9, with the player's own choice at 1.8.9: none for a thrown snowball and for
	 * the drop key, but one for casting a fishing rod.
	 */
	private static void checkSwings(final ClientGameTestContext context, final LegacyServer server) {
		setVersion(context, Features.USE_SWING, GameVersion.V1_8_9);
		setVersion(context, Features.DROP_SWING, GameVersion.V1_8_9);
		checkLeftToViaFabricPlus(context, Features.USE_SWING);
		checkLeftToViaFabricPlus(context, Features.DROP_SWING);
		boolean snowball = swingsAfterKey(context, server, "snowball 2", true);
		boolean rod = swingsAfterKey(context, server, "fishing_rod", true);
		boolean drop = swingsAfterKey(context, server, "dirt 2", false);
		setVersion(context, Features.USE_SWING, GameVersion.CURRENT);
		setVersion(context, Features.DROP_SWING, GameVersion.CURRENT);
		LOGGER.info("Swings on a 1.8.9 server after throwing a snowball, casting a fishing rod, and dropping dirt: {}, {}, and {}",
				snowball, rod, drop);
		check(!snowball && rod && !drop, "on a 1.8.9 server the arm should only swing for the fishing rod, but swung for the "
				+ "snowball: " + snowball + ", the rod: " + rod + ", and the drop: " + drop);
	}

	/** Whether the arm swings after pressing the use or the drop key with {@code item} as the only item. */
	private static boolean swingsAfterKey(final ClientGameTestContext context, final LegacyServer server, final String item,
			final boolean use) {
		server.runCommand("give @a minecraft:" + item);
		context.waitFor(client -> !client.player.getInventory().isEmpty(), COMMAND_TICKS * 10);
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		context.waitTicks(SETTLE_TICKS);
		boolean swung = SwingScenarios.drawnAfter(context,
				() -> context.getInput().pressKey(options -> use ? options.keyUse : options.keyDrop));
		server.runCommand("clear @a");
		server.runCommand("kill @e[type=Item]");
		context.waitFor(client -> client.player.getInventory().isEmpty(), COMMAND_TICKS * 10);
		return swung;
	}

	/** The shapes ViaFabricPlus emulates: with the mod's own left out, the client collides with 1.8.9's. */
	private static void checkShapes(final ClientGameTestContext context, final LegacyServer server, final BlockPos base) {
		VoxelShape body = Block.column(16.0, 0.0, 13.0);
		checkShape(context, server, base, 0, Features.LADDER_SHAPE, "ladder 4", Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0));
		checkShape(context, server, base, 1, Features.LILY_PAD_SHAPE, "waterlily", Block.column(16.0, 0.0, 0.25));
		checkShape(context, server, base, 2, Features.FARMLAND_SHAPE, "farmland", Shapes.block());
		checkShape(context, server, base, 3, Features.PANE_SHAPE, "glass_pane", VersionBlocksGameTest.LONE_PANE_1_8_9);
		checkShape(context, server, base, 4, Features.END_PORTAL_FRAME_SHAPE, "end_portal_frame 4",
				Shapes.or(body, Block.column(6.0, 13.0, 16.0)));
		checkShape(context, server, base, 5, Features.BREWING_STAND_SHAPE, "brewing_stand",
				VersionBlocksGameTest.BREWING_STAND_1_8_9);
		checkShape(context, server, base, 6, Features.CAULDRON_SHAPE, "cauldron", VersionBlocksGameTest.CAULDRON_1_8_9);
		checkShape(context, server, base, 7, Features.HOPPER_SHAPE, "hopper 0", VersionBlocksGameTest.HOPPER_1_8_9);
		checkShape(context, server, base, 8, Features.ANVIL_SHAPE, "anvil 0", Block.box(2.0, 0.0, 0.0, 14.0, 16.0, 16.0));
	}

	/**
	 * Places {@code block}, a 1.8.9 block id and data value, in its own spot, between stone on its east, which a ladder
	 * hangs on, and water below, which a lily pad floats on.
	 */
	private static void checkShape(final ClientGameTestContext context, final LegacyServer server, final BlockPos base,
			final int index, final Feature feature, final String block, final VoxelShape expected) {
		checkLeftToViaFabricPlus(context, feature);
		BlockPos pos = base.offset(4 + 3 * index, 0, 6);
		if (feature == Features.LADDER_SHAPE) {
			setBlock(server, pos.east(), "stone");
		} else if (feature == Features.LILY_PAD_SHAPE) {
			setBlock(server, pos.below(), "water");
		}
		setBlock(server, pos, block);
		context.waitFor(client -> !client.level.getBlockState(pos).isAir());
		context.waitTicks(COMMAND_TICKS);
		VoxelShape shape = BlockScenarios.clientCollision(context, pos);
		String placed = context.computeOnClient(client -> client.level.getBlockState(pos).toString());
		LOGGER.info("Collision of {} on a 1.8.9 server, left to ViaFabricPlus: {}", placed, shape);
		check(VersionBlocksGameTest.same(shape, expected), "the collision of " + placed + " on a 1.8.9 server should be "
				+ expected + ", but is " + shape);
	}

	/** The outlines ViaFabricPlus emulates: with the mod's own left out, a look meets 1.8.9's, once and not twice. */
	private static void checkOutlines(final ClientGameTestContext context, final LegacyServer server, final BlockPos base) {
		checkLeftToViaFabricPlus(context, Features.FENCE_OUTLINE);
		checkLeftToViaFabricPlus(context, Features.WIRE_OUTLINE);
		BlockPos fence = base.offset(4, 0, 12);
		setBlock(server, fence, "fence");
		setBlock(server, fence.east(), "fence");
		setBlock(server, fence.south(), "fence");
		checkOutline(context, fence, Block.box(6.0, 0.0, 6.0, 16.0, 16.0, 16.0));
		BlockPos wire = base.offset(8, 0, 12);
		setBlock(server, wire, "redstone_wire");
		checkOutline(context, wire, Block.column(16.0, 0.0, 1.0));
	}

	private static void checkOutline(final ClientGameTestContext context, final BlockPos pos, final VoxelShape expected) {
		context.waitFor(client -> !client.level.getBlockState(pos).isAir());
		context.waitTicks(COMMAND_TICKS);
		VoxelShape shape = OutlineScenarios.clientAimed(context, pos);
		String placed = context.computeOnClient(client -> client.level.getBlockState(pos).toString());
		LOGGER.info("What a look meets of {} on a 1.8.9 server, left to ViaFabricPlus: {}", placed, shape);
		check(VersionBlocksGameTest.same(shape, expected), "a look at " + placed + " on a 1.8.9 server should meet " + expected
				+ ", but meets " + shape);
	}

	/** Attacking and blocking with a sword, both left to ViaFabricPlus. */
	private static void checkCombat(final ClientGameTestContext context, final LegacyServer server) {
		checkLeftToViaFabricPlus(context, Features.HAND_DIP);
		checkLeftToViaFabricPlus(context, Features.SWORD_BLOCK);
		server.runCommand("give @a iron_sword");
		context.waitFor(client -> client.player.getMainHandItem().is(Items.IRON_SWORD));
		float height = CombatScenarios.handHeightAfterSwing(context);
		LOGGER.info("First-person hand height two ticks after a swing on a 1.8.9 server: {}", height);
		check(height == 1.0F, "the hand should stay up after a swing on a 1.8.9 server, but was at " + height);

		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(SETTLE_TICKS);
		boolean blocking = context.computeOnClient(client -> client.player.isUsingItem()
				&& client.player.getUseItem().getUseAnimation() == ItemUseAnimation.BLOCK);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(SETTLE_TICKS);
		check(blocking, "holding use with a sword should block on a 1.8.9 server");
	}

	/**
	 * A feature ViaFabricPlus does not emulate: from the middle of a block, the client reaches an armor stand 4.25 blocks
	 * away in creative mode, as the server suggests, although the player's own choice is the current release. After declining
	 * it, it does not: ViaVersion tells the client that it reaches 4 blocks.
	 */
	private static void checkCreativeReach(final ClientGameTestContext context, final LegacyServer server, final BlockPos base) {
		BlockPos spot = base.south(12);
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %d %.1f %.1f 0", spot.getX() + 0.5, spot.getY(),
				spot.getZ() + 0.5, EAST));
		server.runCommand(String.format(Locale.ROOT, "summon ArmorStand %.2f %d %.1f {NoGravity:1b}",
				spot.getX() + 0.5 + 4.5, spot.getY(), spot.getZ() + 0.5));
		context.waitFor(client -> client.player.position().distanceTo(Vec3.atBottomCenterOf(spot)) < 1.0E-3
				&& !client.level.getEntitiesOfClass(ArmorStand.class, new AABB(spot).inflate(8.0)).isEmpty());
		context.waitTicks(COMMAND_TICKS);
		check(context.computeOnClient(client -> client.player.isCreative()), "the player should be in creative mode");

		check(clientVersion(context, Features.CREATIVE_REACH) == GameVersion.V1_8_9, "the client should follow the 1.8.9 reach");
		HitResult.Type followed = pick(context);
		configure(context, config -> config.setFollowServer(Features.CREATIVE_REACH, false));
		HitResult.Type declined = pick(context);
		configure(context, config -> config.setFollowServer(Features.CREATIVE_REACH, true));
		LOGGER.info("Aiming at an armor stand 4.25 blocks away in creative mode on a 1.8.9 server, following its reach: {}; "
				+ "declining it: {}", followed, declined);
		check(followed == HitResult.Type.ENTITY, "the suggested reach should reach 4.25 blocks, but found " + followed);
		check(declined == HitResult.Type.MISS, "ViaVersion's reach should not reach 4.25 blocks, but found " + declined);
	}

	private static HitResult.Type pick(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.raycastHitResult(1.0F, client.player).getType());
	}

	private static void checkLeftToViaFabricPlus(final ClientGameTestContext context, final Feature feature) {
		GameVersion version = clientVersion(context, feature);
		check(version == GameVersion.CURRENT, "on a 1.8.9 server the mod should leave " + feature.id()
				+ " to ViaFabricPlus, but applies " + version.id());
	}

	private static void setBlock(final LegacyServer server, final BlockPos pos, final String block) {
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d %s", pos.getX(), pos.getY(), pos.getZ(), block));
	}
}
