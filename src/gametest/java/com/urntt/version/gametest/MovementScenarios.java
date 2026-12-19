package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Small courses that make a movement difference measurable. Each one is built a few blocks away from {@code base},
 * the block the player's feet were in on flat ground, clears its own space first, and leaves the player standing in
 * it. The singleplayer and the dedicated server tests share them.
 */
@SuppressWarnings("UnstableApiUsage")
final class MovementScenarios {
	/** Half the width of a player's box. */
	private static final double HALF_WIDTH = 0.3;
	/** The size of the cleared space around each course, in blocks. */
	private static final int CLEARED = 4;

	private MovementScenarios() {
	}

	/**
	 * A two-block pillar with the player diagonally in front of one of its corners, moved by (0.3, 0, 0.5) in one tick.
	 * Resolving X first lets the player slide along the pillar's side by 0.3 and stops Z at 0.1; resolving Z first
	 * stops X at 0.1 and lets Z run its full 0.5.
	 *
	 * @return how far the player moved in that tick
	 */
	static Vec3 cornerMove(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos pillar = base.offset(6, 0, 0);
		clear(server, pillar);
		fill(server, pillar, pillar.above(), "minecraft:stone");
		teleport(context, server, new Vec3(pillar.getX() - 0.4, pillar.getY(), pillar.getZ() - 0.4), 0.0F);
		return TestSupport.moveOneTick(context, new Vec3(0.3, 0.0, 0.5));
	}

	/**
	 * A one-block wall with the player hovering 0.45 blocks above the ground just in front of it, without gravity, and
	 * moved by (0.3, -0.5, 0) in one tick: the player lands and hits the wall in the same tick. 1.8.9 lifts the player
	 * from the position before the move by 0.6 blocks, over the wall's top, so the player ends up on the wall.
	 *
	 * @return the height of the player's feet above the ground after that tick
	 */
	static double landingStep(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos wall = base.offset(0, 0, 6);
		clear(server, wall);
		fill(server, wall, wall, "minecraft:stone");
		// The attribute command takes a single entity.
		server.runCommand("attribute @p minecraft:gravity base set 0");
		try {
			teleport(context, server, new Vec3(wall.getX() - HALF_WIDTH - 0.01, wall.getY() + 0.45, wall.getZ() + 0.5), -90.0F);
			TestSupport.moveOneTick(context, new Vec3(0.3, -0.5, 0.0));
			return context.computeOnClient(client -> client.player.getY()) - wall.getY();
		} finally {
			server.runCommand("attribute @p minecraft:gravity base reset");
		}
	}

	/**
	 * A one-block step down onto a daylight detector, 0.625 blocks below its top: the player sneaks forward off the step
	 * for two seconds. 1.8.9 lets a sneaking player walk down onto anything within one block below; the current release
	 * only within 0.6 blocks. The server checks the player's movement with its own edge rule, so it accepts the walk
	 * down only if it applies 1.8.9's rule too.
	 *
	 * @return the height of the player's feet above the ground on the client and on the server, read while the player
	 *         still sneaks
	 */
	static Heights sneakOffEdge(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos step = base.offset(-6, 0, 0);
		clear(server, step);
		fill(server, step, step, "minecraft:stone");
		fill(server, step.east(), step.east(), "minecraft:daylight_detector");
		teleport(context, server, new Vec3(step.getX() + 0.5, step.getY() + 1.0, step.getZ() + 0.5), -90.0F);
		context.getInput().holdKey(options -> options.keyShift);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(40);
		// Read the heights while still sneaking: a player held at an edge keeps some velocity, which carries them over
		// it once they stop sneaking.
		double client = context.computeOnClient(minecraft -> minecraft.player.getY()) - step.getY();
		double onServer = server.computeOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().getY()) - step.getY();
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(5);
		return new Heights(client, onServer);
	}

	/** Heights of the player's feet above the ground, as the client and the server see them. */
	record Heights(double client, double server) {
	}

	/** Clears the space a course needs around {@code center}, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos center) {
		fill(server, center.offset(-CLEARED, 0, -CLEARED), center.offset(CLEARED, 3, CLEARED), "minecraft:air");
	}
}
