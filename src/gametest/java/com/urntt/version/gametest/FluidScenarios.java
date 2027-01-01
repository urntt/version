package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.urntt.version.gametest.mixin.LocalPlayerAccessor;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Courses for the water and lava features, built west of {@code base}, the block the player's feet were in on flat
 * ground, away from the other scenarios' courses. Each clears its space before and after, so that no water is left
 * to flow into the next course.
 */
@SuppressWarnings("UnstableApiUsage")
final class FluidScenarios {
	private static final float EAST = -90.0F;
	/** Ticks a course watches the player. */
	private static final int WATCHED_TICKS = 20;
	/** Ticks the sinking player is watched: by then the speed is within a few percent of its limit. */
	private static final int SINKING_TICKS = 15;
	/** Ticks the water takes to flow down the channel: five per block, for seven blocks. */
	private static final int FLOW_TICKS = 60;
	/** Longer than falling 5 blocks and bouncing up again takes. */
	private static final int BOUNCE_TICKS = 40;
	/** The top of a chest and of a bottom slab, above the block's bottom. */
	private static final double CHEST_HEIGHT = 0.875;
	private static final double SLAB_HEIGHT = 0.5;
	/** Half a player's width, and how far the player's box reaches over the fluid beside the block it stands on. */
	private static final double HALF_WIDTH = 0.3;
	private static final double OVERLAP = 0.05;
	/** The top of a stonecutter, below 0.599, so that 1.8.9's box for water still reaches its block. */
	private static final double STONECUTTER_HEIGHT = 0.5625;
	/** Where the feet are placed in the lava pool, above its floor, and how fast the player falls there. */
	private static final double LAVA_FEET_HEIGHT = 0.6;
	private static final double LAVA_FALL_SPEED = 0.2;
	/** Ticks the lava takes to flow one block in the overworld (30), with time to spare. */
	private static final int LAVA_FLOW_TICKS = 45;
	/** The water landing: the feet's height above the pool's floor, the fall distance, the speed, and the ticks watched. */
	private static final double LANDING_HEIGHT = 1.5;
	private static final double LANDING_FALL_DISTANCE = 10.0;
	private static final double LANDING_SPEED = 2.0;
	private static final int LANDING_TICKS = 5;
	/** The speed of a fall through water hanging above the ground, so that one move goes from above it to the ground. */
	private static final double THROUGH_WATER_SPEED = 4.0;
	/** The ticks after which the client sends its position even if it did not change ({@code LocalPlayer.sendPosition}). */
	private static final int POSITION_REMINDER = 20;
	/** How close to the position a player the water moves counts as placed there. */
	private static final double PLACED_DISTANCE = 0.05;

	private FluidScenarios() {
	}

	/**
	 * A column of water seven blocks deep, in glass: the player starts near its top, under water, and sinks without
	 * input.
	 *
	 * @return the player's vertical speed after sinking for {@value #SINKING_TICKS} ticks from rest
	 */
	static double sinkingSpeed(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		return whileSinking(context, server, base, player -> player.getDeltaMovement().y);
	}

	/** The same while the player holds the sneak key. */
	static double divingSpeed(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		context.getInput().holdKey(options -> options.keyShift);
		try {
			return sinkingSpeed(context, server, base);
		} finally {
			context.getInput().releaseKey(options -> options.keyShift);
			context.waitTicks(2);
		}
	}

	/** The same column: how far the player falls according to the client while sinking. */
	static double fallWhileSinking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		return whileSinking(context, server, base, player -> player.fallDistance);
	}

	private static double whileSinking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final ToDoubleFunction<Player> measured) {
		BlockPos column = base.offset(-22, 0, -12);
		clear(server, column, 2, 8);
		fill(server, column.offset(-1, 0, -1), column.offset(1, 7, 1), "minecraft:glass");
		fill(server, column, column.above(6), "minecraft:water");
		place(context, server, Vec3.atBottomCenterOf(column.above(5)));
		context.waitTicks(SINKING_TICKS);
		double value = context.computeOnClient(client -> measured.applyAsDouble(client.player));
		// Down on the floor first, so that clearing the water does not drop the player.
		teleport(context, server, Vec3.atBottomCenterOf(column), EAST);
		clear(server, column, 2, 8);
		return value;
	}

	/**
	 * A water tunnel two blocks high and twelve long, under glass: the player sprints along it on its floor, with the
	 * eyes under water.
	 *
	 * @return the player's horizontal speed after 15 ticks of sprinting
	 */
	static double sprintingSpeed(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = waterTunnel(context, server, base);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(15);
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().horizontalDistance());
		context.getInput().releaseKey(options -> options.keySprint);
		leaveTunnel(context, server, start);
		return speed;
	}

	/**
	 * The same tunnel: the player swims along it.
	 *
	 * @return in how many of the next {@value SprintScenarios#WATCHED_TICKS} ticks the player swims whose sprint has
	 *         {@code left} ticks left
	 */
	static int swimmingAtLimit(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int left) {
		BlockPos start = waterTunnel(context, server, base);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitFor(client -> client.player.isSwimming());
		context.getInput().releaseKey(options -> options.keySprint);
		int ticks = SprintScenarios.countAtLimit(context, left);
		leaveTunnel(context, server, start);
		return ticks;
	}

	private static BlockPos waterTunnel(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-28, 0, 0);
		clear(server, start.offset(6, 0, 0), 8, 4);
		fill(server, start.offset(-1, 0, -1), start.offset(13, 2, 1), "minecraft:glass");
		fill(server, start, start.offset(12, 1, 0), "minecraft:water");
		teleport(context, server, Vec3.atBottomCenterOf(start), EAST);
		return start;
	}

	private static void leaveTunnel(final ClientGameTestContext context, final TestServerContext server, final BlockPos start) {
		context.getInput().releaseKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(false));
		clear(server, start.offset(6, 0, 0), 8, 4);
	}

	/**
	 * A channel on the ground with a water source at its west end: the water flows east and gets shallower with every
	 * block. The player stands without input in the sixth block, where the water is a third of a block deep.
	 *
	 * @return how far the current pushed the player east in {@value #WATCHED_TICKS} ticks
	 */
	static double pushedByCurrent(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-28, 0, 14);
		clear(server, start.offset(5, 0, 0), 7, 3);
		fill(server, start.offset(-1, 0, -1), start.offset(10, 0, -1), "minecraft:stone");
		fill(server, start.offset(-1, 0, 1), start.offset(10, 0, 1), "minecraft:stone");
		fill(server, start.offset(-1, 0, 0), start.offset(-1, 0, 0), "minecraft:stone");
		fill(server, start, start, "minecraft:water");
		context.waitTicks(FLOW_TICKS);
		place(context, server, Vec3.atBottomCenterOf(start.east(5)));
		double x = context.computeOnClient(client -> client.player.getX());
		context.waitTicks(WATCHED_TICKS);
		double pushed = context.computeOnClient(client -> client.player.getX()) - x;
		clear(server, start.offset(5, 0, 0), 7, 3);
		return pushed;
	}

	/**
	 * A column of waterlogged ladders on a stone wall, in glass: the player stands in it at the bottom and walks into
	 * the ladders.
	 *
	 * @return the highest the player's feet got above the bottom
	 */
	static double climbedInWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos column = base.offset(-22, 0, 26);
		clear(server, column, 2, 8);
		fill(server, column.offset(-1, 0, -1), column.offset(1, 6, 1), "minecraft:glass");
		fill(server, column.east(), column.east().above(6), "minecraft:stone");
		fill(server, column, column.above(5), "minecraft:ladder[facing=west,waterlogged=true]");
		teleport(context, server, Vec3.atBottomCenterOf(column), EAST);
		double highest = 0.0;
		context.getInput().holdKey(options -> options.keyUp);
		for (int tick = 0; tick < WATCHED_TICKS; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()) - column.getY());
		}
		context.getInput().releaseKey(options -> options.keyUp);
		clear(server, column, 2, 8);
		return highest;
	}

	/** Whether something holds for the player on the client and on the server, which follows the host. */
	record Sides(boolean client, boolean server) {
		static Sides read(final ClientGameTestContext context, final TestServerContext server, final Predicate<Player> what) {
			return new Sides(context.computeOnClient(client -> what.test(client.player)),
					server.computeOnServer(minecraft -> what.test(minecraft.getPlayerList().getPlayers().getFirst())));
		}
	}

	/** What the player touches at four edges of fluids. */
	record Edges(Sides waterOnChest, Sides lavaAtSide, Sides waterBelowFeet, Sides eyesUnderWater) {
	}

	/**
	 * Four spots at the edge of a fluid:
	 *
	 * <ul>
	 *   <li>on top of a waterlogged chest, 0.875 blocks high, where the water reaches 0.014 blocks above the feet;</li>
	 *   <li>on a bottom slab, with the box reaching 0.05 blocks over a lava source beside it;</li>
	 *   <li>on a stonecutter, 0.5625 blocks high, with the box reaching 0.05 blocks over flowing water beside it that is
	 *       0.444 blocks deep, below the feet;</li>
	 *   <li>on a waterlogged bottom slab at the bottom of a pool three blocks deep, where the eyes are in the top block of
	 *       water, which 1.8.9's box for water does not reach.</li>
	 * </ul>
	 *
	 * @return whether the player is in water on the chest, in lava on the slab, in water on the stonecutter, and under
	 *         water in the pool
	 */
	static Edges atFluidEdges(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos chest = base.offset(-40, 0, 0);
		clear(server, chest, 3, 4);
		fill(server, chest, chest, "minecraft:chest[waterlogged=true]");
		teleport(context, server, new Vec3(chest.getX() + 0.5, chest.getY() + CHEST_HEIGHT, chest.getZ() + 0.5), EAST);
		Sides waterOnChest = Sides.read(context, server, Player::isInWater);
		clear(server, chest, 3, 4);

		BlockPos slab = base.offset(-40, 0, 8);
		clear(server, slab, 3, 4);
		fill(server, slab, slab, "minecraft:smooth_stone_slab[type=bottom]");
		// A lava source held by the slab, which lava cannot flow into, and by stone on its other sides.
		fill(server, slab.offset(1, 0, -1), slab.offset(2, 0, 1), "minecraft:stone");
		fill(server, slab.east(), slab.east(), "minecraft:lava");
		server.runCommand("effect give @a minecraft:fire_resistance 120 0 true");
		teleport(context, server, new Vec3(slab.getX() + 1.0 + OVERLAP - HALF_WIDTH, slab.getY() + SLAB_HEIGHT,
				slab.getZ() + 0.5), EAST);
		Sides lavaAtSide = Sides.read(context, server, Player::isInLava);
		clear(server, slab, 3, 4);

		BlockPos stonecutter = besideShallowWater(context, server, base);
		teleport(context, server, onStonecutter(stonecutter), EAST);
		Sides waterBelowFeet = Sides.read(context, server, Player::isInWater);
		clear(server, stonecutter.east(3), 5, 4);

		BlockPos pool = base.offset(-40, 0, -16);
		clear(server, pool, 3, 5);
		fill(server, pool.offset(-1, 0, -1), pool.offset(1, 3, 1), "minecraft:glass");
		fill(server, pool, pool.above(2), "minecraft:water");
		fill(server, pool, pool, "minecraft:smooth_stone_slab[type=bottom,waterlogged=true]");
		teleport(context, server, new Vec3(pool.getX() + 0.5, pool.getY() + SLAB_HEIGHT, pool.getZ() + 0.5), EAST);
		Sides eyesUnderWater = Sides.read(context, server, Player::isUnderWater);
		clear(server, pool, 3, 5);
		context.waitFor(client -> client.player.onGround());
		return new Edges(waterOnChest, lavaAtSide, waterBelowFeet, eyesUnderWater);
	}

	/**
	 * The stonecutter of {@link #atFluidEdges}, with the water below the feet flowing towards it: the player stands
	 * without input.
	 *
	 * @return how far the water pushed the player west, away from it, from where the player was teleported
	 */
	static double pushedFromBelowFeet(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos stonecutter = besideShallowWater(context, server, base);
		place(context, server, onStonecutter(stonecutter));
		context.waitTicks(WATCHED_TICKS);
		double pushed = onStonecutter(stonecutter).x - context.computeOnClient(client -> client.player.getX());
		clear(server, stonecutter.east(3), 5, 4);
		return pushed;
	}

	/**
	 * Builds a stonecutter, 0.5625 blocks high, at the west end of a channel with a water source at its far end, so that
	 * the water next to the stonecutter is four levels lower, 0.444 blocks deep, and flows west.
	 *
	 * @return the stonecutter's position
	 */
	private static BlockPos besideShallowWater(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		BlockPos stonecutter = base.offset(-40, 0, -8);
		clear(server, stonecutter.east(3), 5, 4);
		fill(server, stonecutter, stonecutter, "minecraft:stonecutter");
		fill(server, stonecutter.offset(1, 0, -1), stonecutter.offset(6, 0, -1), "minecraft:stone");
		fill(server, stonecutter.offset(1, 0, 1), stonecutter.offset(6, 0, 1), "minecraft:stone");
		fill(server, stonecutter.east(6), stonecutter.east(6), "minecraft:stone");
		fill(server, stonecutter.east(5), stonecutter.east(5), "minecraft:water");
		context.waitTicks(FLOW_TICKS);
		return stonecutter;
	}

	/** Where the player stands on the stonecutter, with the box reaching 0.05 blocks over the water beside it. */
	private static Vec3 onStonecutter(final BlockPos stonecutter) {
		return new Vec3(stonecutter.getX() + 1.0 + OVERLAP - HALF_WIDTH, stonecutter.getY() + STONECUTTER_HEIGHT,
				stonecutter.getZ() + 0.5);
	}

	/**
	 * A waterlogged bottom slab, with a wall two blocks high to its east: the water reaches 0.389 blocks above the feet
	 * of a player standing on it, less than the 0.4 below which the current game jumps from the ground.
	 *
	 * @param intoWall whether the player walks into the wall without jumping, or holds jump without moving
	 * @return the highest the player's feet got above the slab in {@value #WATCHED_TICKS} ticks
	 */
	static double inShallowWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final boolean intoWall) {
		BlockPos slab = base.offset(-40, 0, 16);
		clear(server, slab, 3, 4);
		fill(server, slab, slab, "minecraft:smooth_stone_slab[type=bottom,waterlogged=true]");
		fill(server, slab.east(), slab.east().above(), "minecraft:stone");
		double start = slab.getY() + SLAB_HEIGHT;
		teleport(context, server, new Vec3(slab.getX() + 0.5, start, slab.getZ() + 0.5), EAST);
		Function<Options, KeyMapping> key = intoWall ? options -> options.keyUp : options -> options.keyJump;
		context.getInput().holdKey(key);
		double highest = 0.0;
		for (int tick = 0; tick < WATCHED_TICKS; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()) - start);
		}
		context.getInput().releaseKey(key);
		context.waitFor(client -> client.player.onGround());
		clear(server, slab, 3, 4);
		return highest;
	}

	/**
	 * A pool of lava one block deep: the player is placed in it with the feet 0.6 above its floor, where the lava
	 * reaches 0.289 blocks above them, falling at 0.2 blocks per tick.
	 *
	 * @return the player's vertical speed after one tick
	 */
	static double fallingInShallowLava(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos center = base.offset(-40, 0, 24);
		clear(server, center, 3, 4);
		fill(server, center.offset(-2, 0, -2), center.offset(2, 0, 2), "minecraft:stone");
		fill(server, center.offset(-1, 0, -1), center.offset(1, 0, 1), "minecraft:lava");
		server.runCommand("effect give @a minecraft:fire_resistance 120 0 true");
		Vec3 position = new Vec3(center.getX() + 0.5, center.getY() + LAVA_FEET_HEIGHT, center.getZ() + 0.5);
		place(context, server, position);
		context.runOnClient(client -> {
			client.player.setPos(position);
			client.player.setDeltaMovement(0.0, -LAVA_FALL_SPEED, 0.0);
		});
		context.waitTick();
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().y);
		clear(server, center, 3, 4);
		context.waitFor(client -> client.player.onGround());
		return speed;
	}

	/**
	 * A channel with a lava source at its west end: the lava flows east, two levels lower with every block. The player
	 * stands without input in the first block of flowing lava.
	 *
	 * @return how far the lava pushed the player east in {@value #WATCHED_TICKS} ticks
	 */
	static double pushedByLava(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-44, 0, 32);
		clear(server, start.offset(2, 0, 0), 4, 3);
		fill(server, start.offset(-1, 0, -1), start.offset(5, 0, -1), "minecraft:stone");
		fill(server, start.offset(-1, 0, 1), start.offset(5, 0, 1), "minecraft:stone");
		fill(server, start.offset(-1, 0, 0), start.offset(-1, 0, 0), "minecraft:stone");
		fill(server, start, start, "minecraft:lava");
		server.runCommand("effect give @a minecraft:fire_resistance 120 0 true");
		context.waitTicks(LAVA_FLOW_TICKS);
		place(context, server, Vec3.atBottomCenterOf(start.east()));
		double x = context.computeOnClient(client -> client.player.getX());
		context.waitTicks(WATCHED_TICKS);
		double pushed = context.computeOnClient(client -> client.player.getX()) - x;
		clear(server, start.offset(2, 0, 0), 4, 3);
		return pushed;
	}

	/**
	 * A pool of water one block deep on the ground: the player is placed with the feet {@value #LANDING_HEIGHT} blocks
	 * above its floor, above the water, with a fall distance of {@value #LANDING_FALL_DISTANCE} blocks on the server,
	 * and falls {@value #LANDING_SPEED} blocks per tick, so that one move passes through the water and lands on the
	 * floor.
	 *
	 * @return the health the landing took, on the server, which deals fall damage
	 */
	static float landingInShallowWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos pool = base.offset(-40, 0, 40);
		clear(server, pool, 3, 4);
		fill(server, pool.offset(-2, 0, -2), pool.offset(2, 0, 2), "minecraft:stone");
		fill(server, pool.offset(-1, 0, -1), pool.offset(1, 0, 1), "minecraft:water");
		Vec3 start = new Vec3(pool.getX() + 0.5, pool.getY() + LANDING_HEIGHT, pool.getZ() + 0.5);
		float lost = healthLostLanding(context, server, start, LANDING_FALL_DISTANCE, LANDING_SPEED);
		clear(server, pool, 3, 4);
		return lost;
	}

	/**
	 * A water source two blocks above the ground, placed right before the player falls through it from above onto the
	 * ground in one move, after a fall of {@value #LANDING_FALL_DISTANCE} blocks: water flows only five ticks after it is
	 * placed, and the player is in it neither before nor after the move.
	 *
	 * @return the health the landing took, on the server
	 */
	static float fallingThroughWaterAbove(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		BlockPos spot = base.offset(-40, 0, 48);
		clear(server, spot, 3, 6);
		Vec3 start = Vec3.atBottomCenterOf(spot.above(3)).add(0.0, 0.5, 0.0);
		float lost = healthLostLanding(context, server, start, LANDING_FALL_DISTANCE, THROUGH_WATER_SPEED,
				() -> fill(server, spot.above(2), spot.above(2), "minecraft:water"));
		clear(server, spot, 3, 6);
		return lost;
	}

	/**
	 * Places the player at {@code start} with a fall distance of {@code fallDistance} blocks on the server, and lets the
	 * player fall at {@code speed} blocks per tick, so fast that one move lands.
	 *
	 * @return the health the landing took, on the server, which deals fall damage
	 */
	static float healthLostLanding(final ClientGameTestContext context, final TestServerContext server, final Vec3 start,
			final double fallDistance, final double speed) {
		return healthLostLanding(context, server, start, fallDistance, speed, () -> { });
	}

	/** The same, running {@code beforeLanding} on the test thread right before the landing tick. */
	static float healthLostLanding(final ClientGameTestContext context, final TestServerContext server, final Vec3 start,
			final double fallDistance, final double speed, final Runnable beforeLanding) {
		place(context, server, start);
		beforeLanding.run();
		float before = server.computeOnServer(minecraft -> {
			Player player = minecraft.getPlayerList().getPlayers().getFirst();
			player.setHealth(player.getMaxHealth());
			// Another landing's damage just before would otherwise only let the difference to it through.
			player.damageCooldownTime = 0;
			player.fallDistance = fallDistance;
			return player.getHealth();
		});
		context.runOnClient(client -> {
			client.player.setPos(start);
			client.player.setDeltaMovement(0.0, -speed, 0.0);
			// The landing may end where an earlier one did, which the client already sent; it only sends a position
			// again when it changed or when the countdown reaches 20, so let the countdown run out in the landing tick.
			((LocalPlayerAccessor) client.player).versionTest$setPositionReminder(POSITION_REMINDER - 1);
		});
		context.waitTicks(LANDING_TICKS);
		return before - server.computeOnServer(minecraft -> {
			Player player = minecraft.getPlayerList().getPlayers().getFirst();
			float health = player.getHealth();
			player.setHealth(player.getMaxHealth());
			return health;
		});
	}

	/**
	 * Teleports the player to {@code position} in a course where the water moves the player, and stops the player there.
	 * {@link TestSupport#teleport} waits for the player to rest exactly at the position, which a moving player never does.
	 */
	private static void place(final ClientGameTestContext context, final TestServerContext server, final Vec3 position) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %.5f %.5f %.5f %.1f 0", position.x, position.y, position.z, EAST));
		context.waitFor(client -> client.player != null && client.player.position().distanceTo(position) < PLACED_DISTANCE);
		context.runOnClient(client -> client.player.setDeltaMovement(Vec3.ZERO));
	}

	/**
	 * The player falls onto slime blocks from {@code height} blocks above them, and sneaks if {@code sneaks}.
	 *
	 * @return how high they bounce
	 */
	static double bounceOnSlime(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final double height, final boolean sneaks) {
		return bounce(context, server, spot, "minecraft:slime_block", 1.0, height, sneaks);
	}

	/** The same on other blocks, which are {@code thickness} high. */
	static double bounce(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot, final String block,
			final double thickness, final double height, final boolean sneaks) {
		fill(server, spot.offset(-1, 0, -1), spot.offset(1, 0, 1), block);
		if (sneaks) {
			context.getInput().holdKey(options -> options.keyShift);
			context.waitTicks(2);
		}
		double top = spot.getY() + thickness;
		place(context, server, Vec3.atBottomCenterOf(spot).add(0.0, thickness + height, 0.0));
		context.runOnClient(client -> client.player.setPos(spot.getX() + 0.5, top + height, spot.getZ() + 0.5));
		boolean landed = false;
		double highest = 0.0;
		for (int tick = 0; tick < BOUNCE_TICKS; tick++) {
			context.waitTick();
			landed |= context.computeOnClient(client -> client.player.onGround());
			highest = landed ? Math.max(highest, context.computeOnClient(client -> client.player.getY()) - top) : 0.0;
		}
		TestSupport.check(landed, "the player should have landed on " + block);
		context.getInput().releaseKey(options -> options.keyShift);
		teleport(context, server, Vec3.atBottomCenterOf(spot.offset(4, 0, 0)), EAST);
		clear(server, spot, 1, 1);
		return highest;
	}

	/** Clears a box {@code radius} blocks around {@code center} horizontally and {@code height} high, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos center, final int radius, final int height) {
		fill(server, center.offset(-radius, 0, -radius), center.offset(radius, height, radius), "minecraft:air");
	}
}
