package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.urntt.version.gametest.mixin.LocalPlayerAccessor;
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
	/** The length of the ice row, in blocks. */
	private static final int SLIDE_LENGTH = 12;
	/** The height of the ladder column, in blocks. */
	private static final int LADDER_HEIGHT = 6;
	/** The size of the cleared space around each course, in blocks. */
	private static final int CLEARED = 4;
	/** The top of soul sand, above its block's bottom, and the speed the player is given on it. */
	private static final double SOUL_SAND_HEIGHT = 0.875;
	static final double SOUL_SAND_SPEED = 0.3;
	/** The last drop of a landing on flat ground, and the speeds of the moves past a cobweb. */
	private static final double LAST_DROP = 0.5;
	private static final double THROUGH_WEB_SPEED = 3.0;
	private static final double WEB_FALL_SPEED = 4.0;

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
		return moveInto(context, server, base, "minecraft:stone", 0.45, -0.5);
	}

	/** The same move, by {@code fall} downwards, from {@code height} above the ground into {@code block}. */
	static double moveInto(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final String block, final double height, final double fall) {
		BlockPos wall = base.offset(0, 0, 6);
		clear(server, wall);
		fill(server, wall, wall, block);
		// The attribute command takes a single entity.
		server.runCommand("attribute @p minecraft:gravity base set 0");
		try {
			teleport(context, server, new Vec3(wall.getX() - HALF_WIDTH - 0.01, wall.getY() + height, wall.getZ() + 0.5), -90.0F);
			TestSupport.moveOneTick(context, new Vec3(0.3, fall, 0.0));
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

	/**
	 * A row of ice in the ground with a trench beside it: the player stands with the center over the trench, held up by
	 * the 0.05 blocks of the box that are over the ice, and slides along the row from 0.4 blocks per tick for two
	 * seconds. 1.8.9 takes the friction of the block under the center (air, like any ordinary block); the current
	 * release takes the ice's.
	 *
	 * @return how far the player slid
	 */
	static double iceEdgeSlide(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos row = base.offset(-2, -1, -8);
		fill(server, row.offset(0, 1, -2), row.offset(SLIDE_LENGTH, 4, 3), "minecraft:air");
		fill(server, row, row.offset(SLIDE_LENGTH, 0, 0), "minecraft:ice");
		fill(server, row.offset(0, -1, 1), row.offset(SLIDE_LENGTH, 0, 1), "minecraft:air");
		Vec3 start = new Vec3(row.getX() + 1.5, base.getY(), row.getZ() + 1.0 + HALF_WIDTH - 0.05);
		teleport(context, server, start, -90.0F);
		context.runOnClient(client -> client.player.setDeltaMovement(0.4, 0.0, 0.0));
		context.waitTicks(40);
		return context.computeOnClient(client -> client.player.getX()) - start.x;
	}

	/** The player's walk along a seam of soul sand and the speed after one tick on it. */
	record SoulSand(double walked, double speedAfterTick) {
	}

	/**
	 * Two rows of soul sand in the ground, side by side, with the player on the seam between them, the box over both
	 * rows: the player walks east along the seam for a second, and then, without input and in the middle of one block,
	 * is given a speed of {@value #SOUL_SAND_SPEED} blocks per tick east for one tick, which keeps the box in one block
	 * along the rows.
	 *
	 * @return how far the player walked, and the horizontal speed after that tick
	 */
	static SoulSand alongSoulSandSeam(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos row = base.offset(0, -1, -20);
		fill(server, row.offset(-2, 1, -2), row.offset(SLIDE_LENGTH + 2, 4, 3), "minecraft:air");
		fill(server, row, row.offset(SLIDE_LENGTH, 0, 1), "minecraft:soul_sand");
		Vec3 start = new Vec3(row.getX() + 0.5, row.getY() + SOUL_SAND_HEIGHT, row.getZ() + 1.0);
		teleport(context, server, start, -90.0F);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(20);
		double walked = context.computeOnClient(client -> client.player.getX()) - start.x;
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTicks(20);

		teleport(context, server, new Vec3(row.getX() + HALF_WIDTH + 0.05, start.y, start.z), -90.0F);
		context.runOnClient(client -> client.player.setDeltaMovement(SOUL_SAND_SPEED, 0.0, 0.0));
		context.waitTick();
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().x);
		context.waitTicks(20);
		return new SoulSand(walked, speed);
	}

	/**
	 * Flat ground: the player lands from half a block above it, after a fall of {@code fallDistance} blocks before.
	 *
	 * @return the health the landing took
	 */
	static float landing(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final double fallDistance) {
		BlockPos spot = base.offset(0, 0, -28);
		clear(server, spot);
		return FluidScenarios.healthLostLanding(context, server, Vec3.atBottomCenterOf(spot).add(0.0, LAST_DROP, 0.0),
				fallDistance, LAST_DROP + 0.5);
	}

	/**
	 * A cobweb two blocks east of the player, at the feet: the player is given a speed of {@value #THROUGH_WEB_SPEED}
	 * blocks per tick east, so that one move passes through the cobweb and leaves it, and moves on for another tick.
	 *
	 * @return the player's speed after the second tick
	 */
	static double pastCobweb(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(0, 0, -36);
		clear(server, spot);
		fill(server, spot.east(2), spot.east(2), "minecraft:cobweb");
		teleport(context, server, Vec3.atBottomCenterOf(spot), -90.0F);
		context.runOnClient(client -> client.player.setDeltaMovement(THROUGH_WEB_SPEED, 0.0, 0.0));
		context.waitTicks(2);
		double speed = context.computeOnClient(client -> client.player.getDeltaMovement().x);
		context.waitTicks(20);
		clear(server, spot);
		return speed;
	}

	/**
	 * A cobweb two blocks above the ground: the player falls from above it onto the ground in one move, after a fall of
	 * {@code fallDistance} blocks before, without being in the cobweb before or after the move.
	 *
	 * @return the health the landing took
	 */
	static float fallPastCobweb(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final double fallDistance) {
		BlockPos spot = base.offset(0, 0, -44);
		clear(server, spot);
		fill(server, spot.above(2), spot.above(2), "minecraft:cobweb");
		float lost = FluidScenarios.healthLostLanding(context, server, Vec3.atBottomCenterOf(spot.above(3)).add(0.0, 0.5, 0.0),
				fallDistance, WEB_FALL_SPEED);
		clear(server, spot);
		return lost;
	}

	/**
	 * A column of ladders on a wall: the player stands in it without walking into the ladder and holds jump for two
	 * seconds. Holding jump climbs in the current release, but not in 1.8.9, where the player only jumps.
	 *
	 * @return the highest the player's feet got above the ground
	 */
	static double ladderJump(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos wall = base.offset(8, 0, 8);
		clear(server, wall);
		fill(server, wall, wall.above(LADDER_HEIGHT - 1), "minecraft:stone");
		fill(server, wall.north(), wall.north().above(LADDER_HEIGHT - 1), "minecraft:ladder[facing=north]");
		teleport(context, server, new Vec3(wall.getX() + 0.5, wall.getY(), wall.getZ() - 0.5), 0.0F);
		double highest = 0.0;
		context.getInput().holdKey(options -> options.keyJump);
		for (int tick = 0; tick < 40; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()) - wall.getY());
		}
		context.getInput().releaseKey(options -> options.keyJump);
		context.waitFor(client -> client.player.onGround(), 200);
		return highest;
	}

	/**
	 * The player, standing still, is moved 0.02 blocks on the client right after the 20-tick reminder restarted. The
	 * current release sends that position; 1.8.9 waits for 0.03 blocks.
	 *
	 * @return how far the server's position of the player is from the client's three ticks later
	 */
	static double smallMove(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, new Vec3(base.getX() + 0.5, base.getY(), base.getZ() + 0.5), 0.0F);
		context.runOnClient(client -> {
			((LocalPlayerAccessor) client.player).versionTest$setPositionReminder(0);
			client.player.setPos(client.player.getX() + 0.02, client.player.getY(), client.player.getZ());
		});
		context.waitTicks(3);
		double clientX = context.computeOnClient(client -> client.player.getX());
		double serverX = server.computeOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().getX());
		return Math.abs(clientX - serverX);
	}

	/** Heights of the player's feet above the ground, as the client and the server see them. */
	record Heights(double client, double server) {
	}

	/** Clears the space a course needs around {@code center}, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos center) {
		fill(server, center.offset(-CLEARED, 0, -CLEARED), center.offset(CLEARED, 3, CLEARED), "minecraft:air");
	}
}
