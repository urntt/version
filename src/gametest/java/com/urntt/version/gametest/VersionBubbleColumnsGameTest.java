package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.gametest.mixin.ParticleEngineAccessor;
import com.urntt.version.gametest.mixin.ParticleGroupAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import net.minecraft.world.entity.animal.dolphin.Dolphin;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Measures {@link Features#BUBBLE_COLUMNS} above soul sand and above magma blocks: how they move all kinds of entities, the
 * player, and boats, who can breathe in them, and what the player sees and hears of them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionBubbleColumnsGameTest implements FabricClientGameTest {
	private static final int DEPTH = 10;
	/** How long a column takes to grow, a block after the other. */
	private static final int GROWING_TICKS = 80;
	/** Until a boat is thrown, and after that. */
	private static final int BOAT_TICKS = 70;

	private static final String DEEP_OLD = "-0.005 -0.009 -0.018; 0.000 0.001 0.003; -0.030 -0.048 -0.090; -0.050 -0.080 -0.119; -0.030 -0.048 -0.090";
	private static final String DEEP_UP = "0.115 0.267 0.626; 0.059 0.117 0.395; 0.090 0.108 0.150; 0.009 0.016 0.024; 0.090 0.108 0.150";
	private static final String DEEP_DOWN = "-0.065 -0.147 -0.300; -0.029 -0.087 -0.220; -0.119 -0.180 -0.233; -0.080 -0.158 -0.212; -0.119 -0.180 -0.233";
	private static final String TOP_OLD = DEEP_OLD;
	private static final String TOP_UP = "0.095 0.171 0.235; 0.098 0.195 0.327; 0.169 0.211 0.261; 0.049 0.079 0.119; 0.169 0.211 0.261";
	private static final String TOP_DOWN = "-0.035 -0.063 -0.183; -0.029 -0.057 -0.223; -0.089 -0.126 -0.226; -0.080 -0.128 -0.226; -0.089 -0.126 -0.226";
	private static final String DOLPHIN_OLD = "11";
	private static final String DOLPHIN = "4";
	private static final String BOAT_OLD = "it stays";
	private static final String BOAT_UP = "after 60 ticks by 0.600 with 1";
	private static final String BOAT_DOWN = "after 60 ticks by -0.700 with 0";
	private static final String PLAYER_OLD = "3.959 3.862 3.624, at most 4.000";
	private static final String PLAYER_UP = "5.110 8.027 12.145, at most 12.145";
	private static final String PLAYER_DOWN = "3.310 1.810 0.000, at most 4.000";
	private static final String RIDE_OLD = "9.594";
	private static final String RIDE_UP = "12.283";

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("gamerule spawn_mobs false");
			BlockPos up = TestSupport.feet(context).east(6);
			BlockPos down = up.east(8);
			build(server, up, "soul_sand");
			build(server, down, "magma_block");
			waitForServer(context, server, GROWING_TICKS);

			for (BlockPos base : List.of(up, down)) {
				boolean isUp = base == up;
				String where = isUp ? " above soul sand" : " above a magma block";
				compare(context, Features.BUBBLE_COLUMNS, "the vertical speed of an armor stand, an item, a snowball, an arrow, and an ender pearl after 1, 2, and 6 ticks deep" + where,
						() -> server.computeOnServer(minecraft -> speeds(minecraft.overworld(), Vec3.atBottomCenterOf(base.above(3)))),
						DEEP_OLD, isUp ? DEEP_UP : DEEP_DOWN);
				compare(context, Features.BUBBLE_COLUMNS, "the same at the surface" + where,
						() -> server.computeOnServer(minecraft -> speeds(minecraft.overworld(), Vec3.atBottomCenterOf(base.above(DEPTH - 1)).add(0.0, 0.2, 0.0))),
						TOP_OLD, isUp ? TOP_UP : TOP_DOWN);
				compare(context, Features.BUBBLE_COLUMNS, "the air of a pig that had 100 after 5 ticks" + where,
						() -> server.computeOnServer(minecraft -> air(minecraft.overworld(), Vec3.atBottomCenterOf(base.above(3)))), "95", "120");
				compare(context, Features.BUBBLE_COLUMNS, "how high above the ground a dolphin looks for air" + where,
						() -> server.computeOnServer(minecraft -> dolphin(minecraft.overworld(), base)), DOLPHIN_OLD, DOLPHIN);
				compare(context, Features.BUBBLE_COLUMNS, "how a boat moves" + where,
						() -> server.computeOnServer(minecraft -> boat(minecraft.overworld(), Vec3.atBottomCenterOf(base.above(DEPTH)))),
						BOAT_OLD, isUp ? BOAT_UP : BOAT_DOWN);
				compare(context, Features.BUBBLE_COLUMNS, "how high the player is above the ground 5, 10, and 20 ticks after 4" + where,
						() -> path(context, server, base), PLAYER_OLD, isUp ? PLAYER_UP : PLAYER_DOWN);
				compare(context, Features.BUBBLE_COLUMNS, "the sounds of getting into the water" + where,
						() -> sounds(context, server, base), "", isUp ? "block.bubble_column.upwards_inside" : "block.bubble_column.whirlpool_inside");
				compare(context, Features.BUBBLE_COLUMNS, "the bubbles" + where, () -> bubbles(context, server, base), "none",
						isUp ? "BubbleColumnUpParticle" : "WaterCurrentDownParticle");
			}
			rideBoat(context, server, up);
		}
		TestSupport.resetConfig(context);
	}

	/** A tank of glass with still water in it, three blocks wide, and {@code block} below the middle. */
	private static void build(final TestServerContext server, final BlockPos base, final String block) {
		fill(server, base.offset(-2, -1, -2), base.offset(2, DEPTH - 1, 2), "glass");
		fill(server, base.offset(-1, 0, -1), base.offset(1, DEPTH - 1, 1), "water");
		fill(server, base.below(), base.below(), block);
	}

	private static String speeds(final ServerLevel level, final Vec3 place) {
		ItemEntity item = new ItemEntity(level, place.x, place.y, place.z, new ItemStack(Items.DIAMOND));
		ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, level);
		return Stream.of(stand, item, new Snowball(EntityTypes.SNOWBALL, level), new Arrow(EntityTypes.ARROW, level),
				new ThrownEnderpearl(EntityTypes.ENDER_PEARL, level)).map(entity -> speeds(entity, place)).collect(Collectors.joining("; "));
	}

	private static String speeds(final Entity entity, final Vec3 place) {
		List<String> speeds = new ArrayList<>();
		put(entity, place);
		for (int tick = 1; tick <= 6; tick++) {
			tick(entity);
			if (tick <= 2 || tick == 6) {
				speeds.add(number(entity.getDeltaMovement().y));
			}
		}
		return String.join(" ", speeds);
	}

	private static void put(final Entity entity, final Vec3 place) {
		entity.setPos(place);
		entity.setDeltaMovement(Vec3.ZERO);
		entity.setOldPosAndRot();
	}

	private static void tick(final Entity entity) {
		entity.setOldPosAndRot();
		entity.tickCount++;
		entity.tick();
	}

	private static String number(final double value) {
		String number = String.format(Locale.ROOT, "%.3f", value);
		return number.equals("-0.000") ? "0.000" : number;
	}

	/** An armor stand would not drown. */
	private static String air(final ServerLevel level, final Vec3 place) {
		Pig pig = new Pig(EntityTypes.PIG, level);
		pig.setAirSupply(100);
		for (int tick = 0; tick < 5; tick++) {
			put(pig, place);
			tick(pig);
		}
		return String.valueOf(pig.getAirSupply());
	}

	private static String dolphin(final ServerLevel level, final BlockPos base) {
		Dolphin dolphin = new Dolphin(EntityTypes.DOLPHIN, level);
		put(dolphin, Vec3.atBottomCenterOf(base.above(3)));
		tick(dolphin);
		new BreathAirGoal(dolphin).start();
		BlockPos target = dolphin.getNavigation().getTargetPos();
		return target == null ? "nowhere" : String.valueOf(target.getY() - base.getY());
	}

	/** When a boat leaves the surface, how fast, and whether its passenger leaves it then. */
	private static String boat(final ServerLevel level, final Vec3 place) {
		AbstractBoat boat = new Boat(EntityTypes.OAK_BOAT, level, () -> Items.OAK_BOAT);
		ArmorStand passenger = new ArmorStand(EntityTypes.ARMOR_STAND, level);
		put(boat, place.add(0.0, -0.4, 0.0));
		passenger.setPos(place);
		passenger.startRiding(boat, true, false);
		String result = "it stays";
		for (int tick = 1; tick <= BOAT_TICKS; tick++) {
			double before = boat.getDeltaMovement().y;
			tick(boat);
			if (Math.abs(boat.getDeltaMovement().y - before) > 0.4) {
				result = "after " + tick + " ticks by " + number(boat.getDeltaMovement().y) + " with " + boat.getPassengers().size();
				break;
			}
		}
		boat.discard();
		passenger.discard();
		return result;
	}

	/** Starts at rest in the middle of the tank, on the client, which moves the player. */
	private static String path(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		Vec3 start = Vec3.atBottomCenterOf(base.above(4));
		TestSupport.teleport(context, server, start, 0.0F);
		context.runOnClient(client -> {
			client.player.setPos(start);
			client.player.setDeltaMovement(Vec3.ZERO);
		});
		List<String> heights = new ArrayList<>();
		double highest = 0.0;
		for (int tick = 1; tick <= 40; tick++) {
			context.waitTick();
			double height = context.computeOnClient(client -> client.player.getY()) - base.getY();
			highest = Math.max(highest, height);
			if (tick == 5 || tick == 10 || tick == 20) {
				heights.add(number(height));
			}
		}
		return String.join(" ", heights) + ", at most " + number(highest);
	}

	private static String sounds(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base.offset(0, 0, 4)), 0.0F);
		Set<String> heard = BlockScenarios.soundsDuring(context, server, () -> {
			TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base.above(2)), 0.0F);
			waitForServer(context, server, 3);
		}).stream().map(Object::toString).filter(sound -> sound.endsWith("_inside")).collect(Collectors.toSet());
		return heard.stream().map(sound -> sound.replace("minecraft:", "")).sorted().collect(Collectors.joining(", "));
	}

	private static String bubbles(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base.offset(0, 0, 4)), 0.0F);
		context.runOnClient(client -> client.particleEngine.clearParticles());
		context.waitTicks(40);
		String kinds = context.computeOnClient(client -> particles(client, base.getX() + 0.5).filter(name -> name.contains("Column") || name.contains("Current"))
				.distinct().sorted().collect(Collectors.joining(", ")));
		return kinds.isEmpty() ? "none" : kinds;
	}

	/** The kinds of the particles in and next to the column in the middle at {@code x}. */
	private static Stream<String> particles(final Minecraft client, final double x) {
		ParticleEngineAccessor engine = (ParticleEngineAccessor) client.particleEngine;
		return Stream.concat(engine.versionTest$getNew().stream(), engine.versionTest$getGroups().values().stream()
				.flatMap(group -> ((ParticleGroupAccessor) group).versionTest$getParticles().stream()))
				.filter(particle -> Math.abs(particle.getBoundingBox().getCenter().x - x) < 2.0).map(particle -> particle.getClass().getSimpleName());
	}

	/** The one who rows a boat is thrown up with it, which the server has to tell their client. */
	private static void rideBoat(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		compare(context, Features.BUBBLE_COLUMNS, "how high the player gets in a boat above soul sand", () -> {
			server.runOnServer(minecraft -> {
				ServerPlayer player = CombatScenarios.player(minecraft);
				AbstractBoat boat = new Boat(EntityTypes.OAK_BOAT, minecraft.overworld(), () -> Items.OAK_BOAT);
				boat.setPos(Vec3.atBottomCenterOf(base.above(DEPTH)).add(0.0, -0.4, 0.0));
				minecraft.overworld().addFreshEntity(boat);
				player.startRiding(boat, true, false);
			});
			context.waitFor(client -> client.player.getVehicle() != null);
			double highest = 0.0;
			for (int tick = 0; tick < BOAT_TICKS + 10; tick++) {
				context.waitTick();
				highest = Math.max(highest, context.computeOnClient(client -> client.player.getVehicle().getY()) - base.getY());
			}
			server.runOnServer(minecraft -> {
				Entity boat = CombatScenarios.player(minecraft).getVehicle();
				CombatScenarios.player(minecraft).stopRiding();
				boat.discard();
			});
			context.waitFor(client -> client.player.getVehicle() == null);
			return number(highest);
		}, RIDE_OLD, RIDE_UP);
	}
}
