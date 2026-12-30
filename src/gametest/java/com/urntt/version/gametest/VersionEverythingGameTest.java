package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.configure;

import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Goes through all blocks, entities, items, and block menus with every feature as in an older version, which is how players
 * use the mod. Most of what it finds are exceptions, and what {@link VersionLogGameTest} sees in the log.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionEverythingGameTest implements FabricClientGameTest {
	/** Far above the ground, where nothing is around a block. */
	private static final int IN_THE_AIR = 100;
	private static final int ENTITIES_AT_ONCE = 20;
	private static final int ENTITIES_IN_A_ROW = 5;
	private static final int ENTITY_DISTANCE = 4;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode creative @a");
			BlockPos base = TestSupport.feet(context);
			for (GameVersion version : List.of(GameVersion.V1_7_10, GameVersion.V1_8_9)) {
				configure(context, config -> config.applyPreset(version));
				context.waitTicks(2);
				checkShapes(context, server, base.above(IN_THE_AIR), version);
				showEntities(context, server, base, version);
				holdItems(context, server, version, version == GameVersion.V1_8_9);
				openMenus(context, server, base, version);
				check(context.computeOnClient(client -> client.player.isAlive()), "the player should live");
			}
		}
		TestSupport.resetConfig(context);
	}

	/** Every block has shapes, and the client and the server, which follows the host, agree on where players can be. */
	private static void checkShapes(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos,
			final GameVersion version) {
		List<VoxelShape> onClient = context.computeOnClient(client -> collisions(client.level, pos, client.player));
		List<VoxelShape> onServer = server.computeOnServer(minecraft -> collisions(minecraft.overworld(), pos, player(minecraft)));
		List<String> different = new ArrayList<>();
		for (int i = 0; i < onClient.size(); i++) {
			if (Shapes.joinIsNotEmpty(onClient.get(i), onServer.get(i), BooleanOp.NOT_SAME)) {
				different.add(Block.stateById(i) + ": " + onClient.get(i) + " and " + onServer.get(i));
			}
		}
		check(!onClient.isEmpty() && onClient.size() == onServer.size(), "both sides should have the same blocks");
		check(different.isEmpty(), "client and server should have the same collision, but with " + version + " these differ: " + different);
		LOGGER.info("{} block states have the same collision on both sides with {}", onClient.size(), version);
	}

	private static List<VoxelShape> collisions(final Level level, final BlockPos pos, final Player player) {
		CollisionContext context = CollisionContext.of(player);
		List<VoxelShape> shapes = new ArrayList<>();
		for (BlockState state : Block.BLOCK_STATE_REGISTRY) {
			state.getShape(level, pos, context);
			state.getVisualShape(level, pos, context);
			shapes.add(state.getCollisionShape(level, pos, context));
		}
		return shapes;
	}

	private static void showEntities(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final GameVersion version) {
		List<EntityType<?>> types = BuiltInRegistries.ENTITY_TYPE.stream().filter(EntityType::canSummon).toList();
		goTo(server, base);
		for (int from = 0; from < types.size(); from += ENTITIES_AT_ONCE) {
			List<EntityType<?>> group = types.subList(from, Math.min(from + ENTITIES_AT_ONCE, types.size()));
			List<Entity> shown = server.computeOnServer(minecraft -> spawn(minecraft.overworld(), group, base));
			context.waitTicks(4);
			context.takeScreenshot("version-everything-entities-" + version.id() + "-" + from / ENTITIES_AT_ONCE);
			server.runOnServer(minecraft -> shown.forEach(Entity::discard));
			context.waitTick();
		}
		server.runCommand("kill @e[type=!player]");
		LOGGER.info("Showed {} kinds of entities with {}", types.size(), version);
	}

	private static void goTo(final TestServerContext server, final BlockPos pos) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %d %d %d 0 20", pos.getX(), pos.getY(), pos.getZ()));
	}

	private static List<Entity> spawn(final ServerLevel level, final List<EntityType<?>> types, final BlockPos base) {
		List<Entity> spawned = new ArrayList<>();
		for (EntityType<?> type : types) {
			Entity entity = type.create(level, EntitySpawnReason.COMMAND);
			check(entity != null, type + " should exist");
			if (entity instanceof Mob mob) {
				mob.setNoAi(true);
			}
			int column = spawned.size() % ENTITIES_IN_A_ROW - ENTITIES_IN_A_ROW / 2;
			int row = spawned.size() / ENTITIES_IN_A_ROW + 1;
			entity.snapTo(base.getX() + column * ENTITY_DISTANCE, base.getY(), base.getZ() + row * ENTITY_DISTANCE, 180.0F, 0.0F);
			level.addFreshEntity(entity);
			spawned.add(entity);
		}
		return spawned;
	}

	/**
	 * Holds each item in one of the hands, or in the other one with {@code areHandsSwapped}, seen from the player's eyes and from
	 * the front, and uses and swings it at nothing.
	 */
	private static void holdItems(final ClientGameTestContext context, final TestServerContext server, final GameVersion version,
			final boolean areHandsSwapped) {
		List<Item> items = BuiltInRegistries.ITEM.stream().toList();
		int half = (items.size() + 1) / 2;
		CameraType before = context.computeOnClient(client -> client.options.getCameraType());
		server.runCommand("tp @a ~ ~ ~ 0 -80");
		for (int i = 0; i < half; i++) {
			Item first = items.get(i);
			Item second = items.get((i + half) % items.size());
			server.runOnServer(minecraft -> {
				ServerPlayer player = player(minecraft);
				player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(areHandsSwapped ? second : first));
				player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(areHandsSwapped ? first : second));
			});
			CameraType camera = i % 2 == 0 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_FRONT;
			context.runOnClient(client -> client.options.setCameraType(camera));
			context.getInput().pressKey(options -> options.keyAttack);
			context.runOnClient(VersionEverythingGameTest::useItems);
		}
		context.runOnClient(client -> client.options.setCameraType(before));
		server.runCommand("clear @a");
		server.runCommand("kill @e[type=!player]");
		LOGGER.info("Held and used {} items with {}", items.size(), version);
	}

	private static void useItems(final Minecraft client) {
		if (client.gui.screen() != null) {
			client.gui.setScreen(null);
		}
		client.gameMode.releaseUsingItem(client.player);
		for (InteractionHand hand : InteractionHand.values()) {
			ItemStack stack = client.player.getItemInHand(hand);
			check(stack.isEmpty() || !stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.ADVANCED).isEmpty(),
					stack + " should have a tooltip");
			client.gameMode.useItem(client.player, hand);
		}
	}

	/** Opens the menus of all blocks and both inventories, with effects, which older versions show elsewhere. */
	private static void openMenus(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final GameVersion version) {
		BlockPos pos = base.east(3);
		// Using items such as ender pearls has moved the player.
		goTo(server, base);
		server.runCommand("effect give @a speed 1000");
		server.runCommand("effect give @a jump_boost 1000");
		context.waitTicks(2);
		context.runOnClient(client -> client.gui.setScreen(new InventoryScreen(client.player)));
		showScreen(context, "inventory", version);
		context.runOnClient(client -> client.gui.setScreen(new CreativeModeInventoryScreen(client.player, client.level.enabledFeatures(), true)));
		showScreen(context, "creative", version);
		int menus = 0;
		for (Block block : BuiltInRegistries.BLOCK) {
			boolean isOpen = server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				level.setBlockAndUpdate(pos, block.defaultBlockState());
				BlockState state = level.getBlockState(pos);
				return player(minecraft).openMenu(state.getMenuProvider(level, pos)).isPresent();
			});
			if (isOpen) {
				menus++;
				context.waitTicks(2);
				check(context.computeOnClient(client -> client.gui.screen() != null), block + " should show its menu");
				server.runOnServer(minecraft -> player(minecraft).closeContainer());
				context.waitFor(client -> client.gui.screen() == null);
			}
		}
		server.runOnServer(minecraft -> minecraft.overworld().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
		server.runCommand("effect clear @a");
		server.runCommand("kill @e[type=!player]");
		check(menus > 0, "blocks should have menus");
		LOGGER.info("Opened the menus of {} blocks with {}", menus, version);
	}

	private static void showScreen(final ClientGameTestContext context, final String name, final GameVersion version) {
		context.waitTicks(2);
		Screen screen = context.computeOnClient(client -> client.gui.screen());
		check(screen != null, "a screen should be open");
		if (name != null) {
			context.takeScreenshot("version-everything-" + name + "-" + version.id());
			context.runOnClient(client -> client.gui.setScreen(null));
		}
	}

	private static ServerPlayer player(final MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
