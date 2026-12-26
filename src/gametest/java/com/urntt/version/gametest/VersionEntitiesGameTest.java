package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.EntityScenarios.Drawn;
import com.urntt.version.gametest.EntityScenarios.Known;
import com.urntt.version.gametest.EntityScenarios.Pigs;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.LargeFireball;
import net.minecraft.world.entity.projectile.hurtingprojectile.SmallFireball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Measures the features about other entities: how they are followed, and how items in the world are drawn. */
@SuppressWarnings("UnstableApiUsage")
public final class VersionEntitiesGameTest implements FabricClientGameTest {
	private static final double TOLERANCE = 1.0E-4;
	/** The speed a pig gets from one that is 0.3 blocks away, and from one that is one block away. */
	private static final float CLOSE_PUSH = 0.05F * Mth.sqrt(0.3F);
	private static final float FULL_PUSH = 0.05F;
	private static final float AGE = 37.0F;
	/** Stack sizes around every limit at which one more copy is drawn in any version. */
	private static final int[] COUNTS = {1, 2, 5, 6, 15, 16, 17, 20, 21, 31, 32, 33, 40, 41, 48, 49, 64};
	/** What the old versions started a stack's random offsets from. */
	private static final long SEED = 187L;
	/** A new mob's position is sent again after 60 ticks, whether it changed or not. */
	private static final int WATCHED_TICKS = 8;
	private static final int RESEND_TICKS = 70;
	/** 100.5 degrees in 256ths of a full turn, rounded down. */
	private static final double COARSE_TURN = 71.0 * 360.0 / 256.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode creative @a");
			BlockPos base = TestSupport.feet(context);

			checkDroppedHeights(context);
			checkDroppedCopies(context);
			checkFacingSprites(context);
			checkThrownItems(context);
			checkFireballs(context);
			checkPickup(context);
			checkFollowing(context, base.south(6));
			checkPrecision(context, server, base.south(10));
			checkPushedMobs(context, server, base.south(6).above(20));
			checkPushedPlayer(context);
			checkAirRefill(context, server, base.south(6).above(20));
			checkSlimeBounce(context, server, base.south(6).above(20));
			checkPunch(context, server, base.south(6).above(20));
			checkFishingForItems(context, server);
		}
		TestSupport.resetConfig(context);
	}

	/** How high an armor stand and a dropped item bounce after 5 blocks; the player does it in {@link VersionMovementGameTest}. */
	private static void checkSlimeBounce(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		for (GameVersion version : List.of(GameVersion.CURRENT, GameVersion.V1_8_9)) {
			boolean old = version == GameVersion.V1_8_9;
			setVersion(context, Features.SLIME_BOUNCE, version);
			double stand = EntityScenarios.bounceOnSlime(server, spot, 5.0, level -> new ArmorStand(EntityTypes.ARMOR_STAND, level));
			double item = EntityScenarios.bounceOnSlime(server, spot, 5.0, VersionEntitiesGameTest::apple);
			double low = EntityScenarios.bounceOnSlime(server, spot, 0.1, VersionEntitiesGameTest::apple);
			LOGGER.info("How high slime throws back an armor stand and an item after 5 blocks, and an item after 0.1, with {}: {}, {}, {}",
					version.displayName(), stand, item, low);
			checkNear(stand, old ? 3.529 : 3.623, 1.0E-3, "how high an armor stand bounces with " + version.displayName());
			checkNear(item, old ? 0.0 : 2.119, 1.0E-3, "how high an item bounces with " + version.displayName());
			checkNear(low, old ? 0.0 : 0.048, 1.0E-3, "how high an item bounces after 0.1 blocks with " + version.displayName());
		}
		setVersion(context, Features.SLIME_BOUNCE, GameVersion.CURRENT);
	}

	private static ItemEntity apple(final Level level) {
		return new ItemEntity(level, 0.0, 0.0, 0.0, new ItemStack(Items.APPLE));
	}

	/** What Punch II adds to the speed of husks that resist nothing, half, and all of knockback. */
	private static void checkPunch(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		for (GameVersion version : List.of(GameVersion.CURRENT, GameVersion.V1_8_9)) {
			setVersion(context, Features.PUNCH_RESISTANCE, version);
			for (double resistance : new double[] {0.0, 0.5, 1.0}) {
				Vec3 speed = EntityScenarios.punched(server, spot, resistance);
				LOGGER.info("What Punch II adds to a husk that resists {} of knockback, with {}: {}", resistance, version.displayName(), speed);
				double expected = version == GameVersion.V1_8_9 ? 1.2 : 1.2 * (1.0 - resistance);
				checkNear(speed.x, expected, TOLERANCE, "the push of Punch II against a resistance of " + resistance + " with " + version.displayName());
				checkNear(speed.y, expected > 0.0 ? 0.1 : 0.0, TOLERANCE, "its lift");
			}
		}
		setVersion(context, Features.PUNCH_RESISTANCE, GameVersion.CURRENT);
	}

	private static void checkFishingForItems(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.holdItem(context, server, "minecraft:fishing_rod");
		EntityScenarios.Reeled current = EntityScenarios.fishForItem(server);
		setVersion(context, Features.HOOK_ITEMS, GameVersion.V1_8_9);
		EntityScenarios.Reeled old = EntityScenarios.fishForItem(server);
		setVersion(context, Features.HOOK_ITEMS, GameVersion.CURRENT);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		LOGGER.info("What reeling in a dropped item does, current: {}; 1.8.9: {}", current, old);
		check(current != null && Math.abs(current.share() - 0.1) < TOLERANCE && current.cost() == 3,
				"a bobber should hook an item now, pull it by a tenth of the way, and cost 3, but " + current);
		check(old == null, "with 1.8.9 a bobber should pass an item, but hooked it: " + old);
	}

	private static List<Drawn> dropped(final ClientGameTestContext context, final ItemStack item, final int count) {
		return EntityScenarios.dropped(context, item, count, AGE, new CameraRenderState());
	}

	/** How high the middle of a dropped item is at the lowest point of its bobbing. */
	private static void checkDroppedHeights(final ClientGameTestContext context) {
		Map<GameVersion, double[]> expected = new LinkedHashMap<>();
		expected.put(GameVersion.CURRENT, new double[] {0.3125, 0.1875});
		expected.put(GameVersion.V1_8_9, new double[] {0.25, 0.25});
		expected.put(GameVersion.V1_7_10, new double[] {0.25, 0.125});
		expected.forEach((version, heights) -> {
			setVersion(context, Features.DROPPED_ITEMS, version);
			double flat = dropped(context, new ItemStack(Items.DIAMOND), 1).getFirst().middle().y();
			double block = dropped(context, new ItemStack(Items.STONE), 1).getFirst().middle().y();
			LOGGER.info("How high the middles of a dropped diamond and stone are at their lowest with {}: {} and {}",
					version.displayName(), flat, block);
			checkNear(flat, heights[0], TOLERANCE, "the height of a dropped diamond with " + version.displayName());
			checkNear(block, heights[1], TOLERANCE, "the height of dropped stone with " + version.displayName());
		});
		setVersion(context, Features.DROPPED_ITEMS, GameVersion.CURRENT);
	}

	private static void checkDroppedCopies(final ClientGameTestContext context) {
		checkCounts(context, GameVersion.CURRENT, List.of(1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5),
				List.of(1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5));
		checkCounts(context, GameVersion.V1_8_9, List.of(1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5),
				List.of(1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5));
		checkCounts(context, GameVersion.V1_7_10, List.of(1, 2, 2, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 4, 4),
				List.of(1, 2, 2, 3, 3, 3, 3, 3, 4, 4, 4, 4, 4, 5, 5, 5, 5));

		List<Vec3> current = offsets(dropped(context, new ItemStack(Items.DIAMOND), 64), EntityScenarios.spin(AGE));
		check(current.stream().skip(1).allMatch(offset -> Math.abs(offset.x() - current.getFirst().x()) > TOLERANCE),
				"the current copies of a dropped flat item should be shifted sideways, but are at " + current);
		for (GameVersion version : List.of(GameVersion.V1_8_9, GameVersion.V1_7_10)) {
			setVersion(context, Features.DROPPED_ITEMS, version);
			boolean older = version == GameVersion.V1_7_10;
			List<Vec3> flat = offsets(dropped(context, new ItemStack(Items.DIAMOND), 64), EntityScenarios.spin(AGE));
			List<Vec3> blocks = offsets(dropped(context, new ItemStack(Items.STONE), 64), EntityScenarios.spin(AGE));
			LOGGER.info("Where the copies of 64 dropped diamonds and stones are drawn with {}: {} and {}", version.displayName(),
					flat, blocks);
			double spacing = older ? 0.0421875 : 0.046875;
			for (int copy = 1; copy < flat.size(); copy++) {
				checkOffset(flat.get(copy).subtract(flat.get(copy - 1)), new Vec3(0.0, 0.0, spacing), "the step to flat copy " + copy);
			}
			// 1.8.9 centered the copies on the entity.
			double middle = (flat.getFirst().z() + flat.getLast().z()) / 2.0;
			checkNear(middle, older ? 0.0421875 / 2.0 - 0.015625 : 0.0, TOLERANCE, "the middle of the flat copies with " + version.displayName());
			Random random = new Random(SEED);
			for (int copy = 1; copy < blocks.size(); copy++) {
				double spread = older ? 0.2 : 0.15;
				Vec3 offset = new Vec3((random.nextFloat() * 2.0F - 1.0F) * spread, (random.nextFloat() * 2.0F - 1.0F) * spread,
						(random.nextFloat() * 2.0F - 1.0F) * spread);
				checkOffset(blocks.get(copy).subtract(blocks.getFirst()), offset, "block copy " + copy + " with " + version.displayName());
			}
		}
		setVersion(context, Features.DROPPED_ITEMS, GameVersion.CURRENT);
	}

	private static void checkCounts(final ClientGameTestContext context, final GameVersion version, final List<Integer> flat,
			final List<Integer> blocks) {
		setVersion(context, Features.DROPPED_ITEMS, version);
		check(copies(context, Items.DIAMOND.getDefaultInstance()).equals(flat), "stacks of flat items should show " + flat
				+ " copies with " + version.displayName() + ", but show " + copies(context, Items.DIAMOND.getDefaultInstance()));
		check(copies(context, Items.STONE.getDefaultInstance()).equals(blocks), "stacks of blocks should show " + blocks
				+ " copies with " + version.displayName() + ", but show " + copies(context, Items.STONE.getDefaultInstance()));
		setVersion(context, Features.DROPPED_ITEMS, GameVersion.CURRENT);
	}

	private static List<Integer> copies(final ClientGameTestContext context, final ItemStack item) {
		List<Integer> copies = new ArrayList<>();
		for (int count : COUNTS) {
			copies.add(dropped(context, item, count).size());
		}
		return copies;
	}

	/** Where the copies are from the entity's vertical axis, before the item spun by {@code spin}. */
	private static List<Vec3> offsets(final List<Drawn> drawn, final float spin) {
		return drawn.stream().map(copy -> copy.middle().yRot(-spin)).toList();
	}

	private static void checkOffset(final Vec3 actual, final Vec3 expected, final String what) {
		check(actual.distanceTo(expected) < TOLERANCE, what + " should be at " + expected + ", but is at " + actual);
	}

	private static void checkFacingSprites(final ClientGameTestContext context) {
		CameraRenderState camera = new CameraRenderState();
		camera.yRot = 30.0F;
		Vec3 view = Vec3.directionFromRotation(0.0F, camera.yRot);
		setVersion(context, Features.FLAT_DROPPED_ITEMS, GameVersion.V1_7_10);
		for (float age : new float[] {0.0F, AGE}) {
			List<Drawn> sprites = EntityScenarios.dropped(context, new ItemStack(Items.DIAMOND), 64, age, camera);
			LOGGER.info("64 dropped diamonds as 1.7.10's sprites, seen along {}, after {} ticks: {}", view, age, sprites);
			check(sprites.size() == 5, "64 sprites should show 5 copies, but show " + sprites.size());
			for (Drawn sprite : sprites) {
				checkOffset(sprite.front(), view.scale(-1.0), "the front of a sprite");
				checkOffset(sprite.lit(), new Vec3(0.0, 1.0, 0.0), "the side of a sprite the light sees");
				check(sprite.depth() < 0.01, "a sprite should have next to no depth, but it has " + sprite.depth());
			}
			Random random = new Random(SEED);
			for (int copy = 1; copy < sprites.size(); copy++) {
				Vec3 offset = new Vec3((random.nextFloat() * 2.0F - 1.0F) * 0.15, (random.nextFloat() * 2.0F - 1.0F) * 0.15,
						(random.nextFloat() * 2.0F - 1.0F) * 0.15);
				checkOffset(sprites.get(copy).middle().subtract(sprites.getFirst().middle()), offset, "sprite copy " + copy);
			}
		}
		Drawn block = EntityScenarios.dropped(context, new ItemStack(Items.STONE), 1, AGE, camera).getFirst();
		check(Math.abs(block.front().dot(view)) < 0.999 && block.depth() > 0.2, "a dropped block should still spin, but it is " + block);
		setVersion(context, Features.FLAT_DROPPED_ITEMS, GameVersion.CURRENT);
		Drawn spinning = EntityScenarios.dropped(context, new ItemStack(Items.DIAMOND), 1, AGE, camera).getFirst();
		checkOffset(spinning.front(), new Vec3(0.0, 0.0, 1.0).yRot(EntityScenarios.spin(AGE)), "the front of a spinning item");
	}

	/** The camera looks north, so a thrown item that faces it shows its front to the south. */
	private static void checkThrownItems(final ClientGameTestContext context) {
		Function<ClientLevel, Entity> snowball = level -> new Snowball(level, 0.0, 0.0, 0.0, new ItemStack(Items.SNOWBALL));
		Function<ClientLevel, Entity> rocket = level -> new FireworkRocketEntity(level, 0.0, 0.0, 0.0,
				new ItemStack(Items.FIREWORK_ROCKET));
		Function<ClientLevel, Entity> shotRocket = level -> new FireworkRocketEntity(level, new ItemStack(Items.FIREWORK_ROCKET), 0.0,
				0.0, 0.0, true);
		Function<ClientLevel, Entity> fireball = level -> new SmallFireball(level, 0.0, 0.0, 0.0, Vec3.ZERO);
		List<Drawn> current = new ArrayList<>();
		List<Drawn> old = new ArrayList<>();
		for (Function<ClientLevel, Entity> thrown : List.of(snowball, rocket, shotRocket, fireball)) {
			current.add(EntityScenarios.thrown(context, thrown).getFirst());
			setVersion(context, Features.THROWN_ITEMS, GameVersion.V1_8_9);
			old.add(EntityScenarios.thrown(context, thrown).getFirst());
			setVersion(context, Features.THROWN_ITEMS, GameVersion.CURRENT);
		}
		LOGGER.info("A thrown snowball, a firework rocket, one from a crossbow, and a small fireball, current: {}; 1.8.9: {}",
				current, old);
		for (int item = 0; item < 2; item++) {
			checkOffset(current.get(item).middle(), new Vec3(0.0, 0.125, 0.0), "the middle of a thrown item");
			checkOffset(current.get(item).front(), new Vec3(0.0, 0.0, 1.0), "the front of a thrown item");
			checkOffset(old.get(item).middle(), Vec3.ZERO, "the middle of 1.8.9's thrown item");
			checkOffset(old.get(item).front(), new Vec3(0.0, 0.0, -1.0), "the front of 1.8.9's thrown item");
		}
		for (int item = 2; item < 4; item++) {
			check(old.get(item).equals(current.get(item)), "1.8.9's thrown items should not change " + current.get(item) + ", but it is "
					+ old.get(item));
		}
	}

	/** Fireballs seen by a camera that looks east and 30 degrees down. */
	private static void checkFireballs(final ClientGameTestContext context) {
		CameraRenderState camera = new CameraRenderState();
		camera.orientation.rotationYXZ(-Mth.HALF_PI, -Mth.PI / 6.0F, 0.0F);
		Vec3 up = new Vec3(camera.orientation.transform(new Vector3f(0.0F, 1.0F, 0.0F)));
		Vec3 back = new Vec3(camera.orientation.transform(new Vector3f(0.0F, 0.0F, 1.0F)));
		List<Function<ClientLevel, Entity>> fireballs = List.of(level -> new LargeFireball(EntityTypes.FIREBALL, level),
				level -> new SmallFireball(EntityTypes.SMALL_FIREBALL, level));
		double[] widths = {1.5, 0.375};
		double[] oldWidths = {2.0, 0.5};
		for (int size = 0; size < 2; size++) {
			Drawn current = EntityScenarios.thrown(context, fireballs.get(size), camera).getFirst();
			setVersion(context, Features.FIREBALLS, GameVersion.V1_8_9);
			Drawn old = EntityScenarios.thrown(context, fireballs.get(size), camera).getFirst();
			setVersion(context, Features.FIREBALLS, GameVersion.CURRENT);
			LOGGER.info("A {} fireball, current: {}; 1.8.9: {}", size == 0 ? "large" : "small", current, old);
			checkNear(current.width(), widths[size], TOLERANCE, "the width of a fireball now");
			checkOffset(current.middle(), up.scale(widths[size] / 4.0), "the middle of a fireball now");
			checkOffset(current.lit(), back, "the side of a fireball the light sees now");
			checkNear(old.width(), oldWidths[size], TOLERANCE, "the width of a fireball with 1.8.9");
			checkOffset(old.middle(), up.scale(oldWidths[size] / 4.0), "the middle of a fireball with 1.8.9");
			checkOffset(old.front(), back, "the front of a fireball with 1.8.9");
			checkOffset(old.lit(), up, "the side of a fireball the light sees with 1.8.9");
			check(old.depth() < 0.05, "1.8.9's fireball should have next to no depth, but it has " + old.depth());
		}
		Function<ClientLevel, Entity> snowball = level -> new Snowball(level, 0.0, 0.0, 0.0, new ItemStack(Items.SNOWBALL));
		Drawn before = EntityScenarios.thrown(context, snowball).getFirst();
		setVersion(context, Features.FIREBALLS, GameVersion.V1_8_9);
		Drawn after = EntityScenarios.thrown(context, snowball).getFirst();
		setVersion(context, Features.FIREBALLS, GameVersion.CURRENT);
		check(after.equals(before), "1.8.9's fireballs should not change a snowball, but it went from " + before + " to " + after);
	}

	private static void checkPickup(final ClientGameTestContext context) {
		Map<GameVersion, double[]> expected = new LinkedHashMap<>();
		expected.put(GameVersion.CURRENT, new double[] {0.81, 0.87});
		expected.put(GameVersion.V1_8_9, new double[] {0.5, 0.5});
		expected.put(GameVersion.V1_7_10, new double[] {1.12, -0.5});
		expected.forEach((version, heights) -> {
			setVersion(context, Features.PICKUP_ANIM, version);
			double own = EntityScenarios.pickupHeight(context, client -> client.player);
			double other = EntityScenarios.pickupHeight(context, client -> EntityScenarios.clientOnlyHusk(client, new Vec3(1.0, 70.0, 1.0)));
			LOGGER.info("How high above the feet of the player and of a husk a picked up item flies with {}: {} and {}",
					version.displayName(), own, other);
			checkNear(own, heights[0], TOLERANCE, "the height of an item the player picks up with " + version.displayName());
			checkNear(other, heights[1], TOLERANCE, "the height of an item a husk picks up with " + version.displayName());
		});
		setVersion(context, Features.PICKUP_ANIM, GameVersion.CURRENT);
	}

	private static void checkFollowing(final ClientGameTestContext context, final BlockPos spot) {
		List<Vec3> current = EntityScenarios.follow(context, spot, 2, 5);
		setVersion(context, Features.ENTITY_LERP, GameVersion.V1_8_9);
		List<Vec3> old = EntityScenarios.follow(context, spot, 2, 5);
		setVersion(context, Features.ENTITY_LERP, GameVersion.CURRENT);
		LOGGER.info("A mob told to go east and then south, and two ticks later up, at the end of each tick, current: {}; 1.8.9: {}",
				current, old);
		// Two steps within three ticks: two thirds of a step each tick.
		checkOffset(current.get(0), new Vec3(2.0 / 3.0, 0.0, 0.0), "the current mob after 1 tick");
		checkOffset(current.get(1), new Vec3(1.0, 0.0, 1.0 / 3.0), "the current mob after 2 ticks");
		check(current.get(2).z() > 1.0 / 3.0 && current.get(2).x() > 1.0 - TOLERANCE, "the current mob should finish its first way "
				+ "before the second, but goes " + current);
		// Straight to the end in three ticks, and from there two ticks later straight to the new end.
		checkOffset(old.get(0), new Vec3(1.0 / 3.0, 0.0, 1.0 / 3.0), "1.8.9's mob after 1 tick");
		checkOffset(old.get(1), new Vec3(2.0 / 3.0, 0.0, 2.0 / 3.0), "1.8.9's mob after 2 ticks");
		for (int tick = 1; tick <= 3; tick++) {
			checkOffset(old.get(1 + tick), new Vec3((2.0 + tick / 3.0) / 3.0, tick / 3.0, (2.0 + tick / 3.0) / 3.0),
					"1.8.9's mob " + tick + " ticks after its new position");
		}
	}

	/**
	 * How fast a pig that pushes another makes both of them: 0.05 blocks per tick from one block away, and the square root of
	 * the distance times that when closer.
	 */
	private static void checkPushedMobs(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		Vec2 both = new Vec2(CLOSE_PUSH, CLOSE_PUSH);
		checkPushes(server, spot, "now", Map.of(Pigs.TOUCHING, both, Pigs.NEAR, Vec2.ZERO, Pigs.PUSHED_ON_LADDER, Vec2.ZERO,
				Pigs.PUSHER_ON_LADDER, new Vec2(0.0F, CLOSE_PUSH), Pigs.PUSHED_DYING, Vec2.ZERO));
		check(EntityScenarios.crowded(server, spot, Pigs.TOUCHING) && !EntityScenarios.crowded(server, spot, Pigs.NEAR), "a crowd should hurt those that touch now");
		setVersion(context, Features.ENTITY_PUSH, GameVersion.V1_8_9);
		checkPushes(server, spot, "with 1.8.9", Map.of(Pigs.TOUCHING, both, Pigs.NEAR, new Vec2(FULL_PUSH, FULL_PUSH),
				Pigs.PUSHED_ON_LADDER, both, Pigs.PUSHER_ON_LADDER, both, Pigs.PUSHED_DYING, both));
		check(EntityScenarios.crowded(server, spot, Pigs.TOUCHING) && !EntityScenarios.crowded(server, spot, Pigs.NEAR), "a crowd should still only hurt those "
				+ "that touch with 1.8.9's pushing");
		setVersion(context, Features.ENTITY_PUSH, GameVersion.CURRENT);
	}

	private static void checkPushes(final TestServerContext server, final BlockPos spot, final String version,
			final Map<Pigs, Vec2> expected) {
		for (Pigs pigs : Pigs.values()) {
			Vec2 speeds = EntityScenarios.pushedPigs(server, spot, pigs);
			LOGGER.info("The speeds that a pig gives itself and another when it pushes ({}) {}: {} and {}", pigs, version, speeds.x, speeds.y);
			checkNear(speeds.x, expected.get(pigs).x, TOLERANCE, "the speed of the pushing pig (" + pigs + ") " + version);
			checkNear(speeds.y, expected.get(pigs).y, TOLERANCE, "the speed of the pushed pig (" + pigs + ") " + version);
		}
	}

	/** A mob inside the player's box pushes them until they do not touch, and does not in 1.8.9. */
	private static void checkPushedPlayer(final ClientGameTestContext context) {
		double current = EntityScenarios.pushedPlayer(context);
		setVersion(context, Features.ENTITY_PUSH, GameVersion.V1_8_9);
		double old = EntityScenarios.pushedPlayer(context);
		setVersion(context, Features.ENTITY_PUSH, GameVersion.CURRENT);
		LOGGER.info("How far a mob pushes the player within 20 ticks, current: {}; 1.8.9: {}", current, old);
		check(current > 0.25 && current < 0.8, "a mob should push the player away now, but the player moved by " + current);
		checkNear(old, 0.0, 1.0E-9, "how far a mob pushes the player with 1.8.9");
	}

	/** The air of a pig after a tick above the water, from 100 and from 298, and under water, without and with Water Breathing. */
	private static void checkAirRefill(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		List<Integer> current = airs(server, spot);
		setVersion(context, Features.AIR_REFILL, GameVersion.V1_8_9);
		List<Integer> old = airs(server, spot);
		setVersion(context, Features.AIR_REFILL, GameVersion.CURRENT);
		LOGGER.info("The air of a pig after a tick above the water, from 100 and from 298, and from 100 under water, without and "
				+ "with Water Breathing, current: {}; 1.8.9: {}", current, old);
		check(current.equals(List.of(104, 300, 99, 104)), "air should come back 4 at a time now, but is " + current);
		check(old.equals(List.of(300, 300, 99, 100)), "air should come back at once and only above the water with 1.8.9, but is " + old);
	}

	private static List<Integer> airs(final TestServerContext server, final BlockPos spot) {
		return List.of(EntityScenarios.airAfterTick(server, spot, 100, Blocks.AIR, false), EntityScenarios.airAfterTick(server, spot, 298, Blocks.AIR, false),
				EntityScenarios.airAfterTick(server, spot, 100, Blocks.WATER, false), EntityScenarios.airAfterTick(server, spot, 100, Blocks.WATER, true));
	}

	private static void checkPrecision(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		List<Consumer<Husk>> changes = List.of(husk -> husk.setPos(husk.getX() + 0.1, husk.getY(), husk.getZ()),
				husk -> husk.setPos(husk.getX() + 0.03, husk.getY(), husk.getZ()),
				husk -> {
					husk.setYRot(4.0F);
					husk.setYHeadRot(4.0F);
				},
				husk -> {
					husk.setYRot(10.0F);
					husk.setYHeadRot(10.0F);
				},
				husk -> husk.setDeltaMovement(0.015, 0.0, 0.0),
				// Too far for a packet with only the difference, so the whole position is sent, now with exact rotations.
				husk -> {
					husk.setPos(husk.getX(), husk.getY() + 10.0, husk.getZ());
					husk.setYRot(100.5F);
					husk.setYHeadRot(100.5F);
				});
		List<Known> current = watch(context, server, spot, WATCHED_TICKS, changes);
		setVersion(context, Features.ENTITY_PRECISION, GameVersion.V1_8_9);
		List<Known> old = watch(context, server, spot, WATCHED_TICKS, changes);
		List<Known> resent = watch(context, server, spot, RESEND_TICKS, changes.subList(0, 1));
		setVersion(context, Features.ENTITY_PRECISION, GameVersion.CURRENT);
		LOGGER.info("What the client knows about a mob that moves by 0.1 and 0.03 blocks, turns to 4 and to 10 degrees, gets a "
				+ "speed of 0.015, and turns to 100.5 degrees while it moves up by 10 blocks, current: {}; 1.8.9: {}; and 70 ticks after moving by 0.1 with 1.8.9: {}", current, old, resent);
		checkNear(current.get(0).moved(), 0.1, 1.0E-3, "the move by 0.1 now");
		checkNear(current.get(1).moved(), 0.13, 1.0E-3, "the move by 0.13 now");
		checkNear(current.get(2).yaw(), 4.0, 1.5, "the turn by 4 degrees now");
		checkNear(current.get(2).headYaw(), 4.0, 1.5, "the head's turn by 4 degrees now");
		check(current.get(4).speed() > 0.005, "the client should now learn of a speed of 0.015, but knows " + current.get(4));
		checkNear(current.get(5).yaw(), 100.5, 1.0E-3, "the turn to 100.5 degrees with the whole position now");
		checkNear(current.get(5).headYaw(), 100.5, 1.0E-3, "the head's turn to 100.5 degrees with the whole position now");
		checkNear(old.get(0).moved(), 0.0, 1.0E-6, "the move by 0.1 with 1.8.9");
		checkNear(old.get(1).moved(), 0.125, 1.0E-6, "the move by 0.13 with 1.8.9");
		checkNear(old.get(2).yaw(), 0.0, 1.0E-3, "the turn by 4 degrees with 1.8.9");
		checkNear(old.get(2).headYaw(), 0.0, 1.0E-3, "the head's turn by 4 degrees with 1.8.9");
		checkNear(old.get(3).yaw(), 10.0, 1.5, "the turn by 10 degrees with 1.8.9");
		checkNear(old.get(3).headYaw(), 10.0, 1.5, "the head's turn by 10 degrees with 1.8.9");
		checkNear(old.get(4).speed(), 0.0, 1.0E-6, "the speed of 0.015 with 1.8.9");
		checkNear(old.get(5).yaw(), COARSE_TURN, 1.0E-3, "the turn to 100.5 degrees with the whole position with 1.8.9");
		checkNear(old.get(5).headYaw(), COARSE_TURN, 1.0E-3, "the head's turn to 100.5 degrees with the whole position with 1.8.9");
		checkNear(resent.getFirst().moved(), 3.0 / 32.0, 1.0E-6, "the move by 0.1 with 1.8.9 once every position is sent again");
	}

	@SuppressWarnings("unchecked")
	private static List<Known> watch(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final int ticks, final List<Consumer<Husk>> changes) {
		return EntityScenarios.watch(context, server, spot, ticks, changes.toArray(Consumer[]::new));
	}

	private static void checkNear(final double actual, final double expected, final double tolerance, final String what) {
		check(Math.abs(actual - expected) <= tolerance, what + " should be " + expected + ", but is " + actual);
	}
}
