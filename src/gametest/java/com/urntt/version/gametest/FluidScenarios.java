package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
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
		BlockPos column = base.offset(-22, 0, -12);
		clear(server, column, 2, 8);
		fill(server, column.offset(-1, 0, -1), column.offset(1, 7, 1), "minecraft:glass");
		fill(server, column, column.above(6), "minecraft:water");
		place(context, server, Vec3.atBottomCenterOf(column.above(5)));
		context.waitTicks(SINKING_TICKS);
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().y);
		// Down on the floor first, so that clearing the water does not drop the player.
		teleport(context, server, Vec3.atBottomCenterOf(column), EAST);
		clear(server, column, 2, 8);
		return speed;
	}

	/**
	 * A water tunnel two blocks high and twelve long, under glass: the player sprints along it on its floor, with the
	 * eyes under water.
	 *
	 * @return the player's horizontal speed after 15 ticks of sprinting
	 */
	static double sprintingSpeed(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-28, 0, 0);
		clear(server, start.offset(6, 0, 0), 8, 4);
		fill(server, start.offset(-1, 0, -1), start.offset(13, 2, 1), "minecraft:glass");
		fill(server, start, start.offset(12, 1, 0), "minecraft:water");
		teleport(context, server, Vec3.atBottomCenterOf(start), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(15);
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().horizontalDistance());
		context.getInput().releaseKey(options -> options.keySprint);
		context.getInput().releaseKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(false));
		clear(server, start.offset(6, 0, 0), 8, 4);
		return speed;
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

	/**
	 * Teleports the player to {@code position} in a course where the water moves the player, and stops the player there.
	 * {@link TestSupport#teleport} waits for the player to rest exactly at the position, which a moving player never does.
	 */
	private static void place(final ClientGameTestContext context, final TestServerContext server, final Vec3 position) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %.5f %.5f %.5f %.1f 0", position.x, position.y, position.z, EAST));
		context.waitFor(client -> client.player != null && client.player.position().distanceTo(position) < PLACED_DISTANCE);
		context.runOnClient(client -> client.player.setDeltaMovement(Vec3.ZERO));
	}

	/** Clears a box {@code radius} blocks around {@code center} horizontally and {@code height} high, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos center, final int radius, final int height) {
		fill(server, center.offset(-radius, 0, -radius), center.offset(radius, height, radius), "minecraft:air");
	}
}
