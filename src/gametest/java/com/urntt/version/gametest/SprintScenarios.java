package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.urntt.version.client.movement.SprintTimer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;

/**
 * Courses for the sprint rules. Each one is a straight run east, built a few blocks away from {@code base}, the block
 * the player's feet were in on flat ground, away from the courses of {@link MovementScenarios}. The player starts
 * sprinting with forward held, then the course adds what may stop it, and the scenario counts the ticks in which the
 * player is still sprinting.
 */
@SuppressWarnings("UnstableApiUsage")
final class SprintScenarios {
	/** How many ticks each scenario watches the player. */
	static final int WATCHED_TICKS = 8;
	/** How far the player turns each tick to run in a circle five blocks wide, in degrees. */
	private static final float CIRCLE_TURN = 6.0F;
	/**
	 * How long a tap of sneak lasts here. The server tells the player that they sneak and do not sprint, in every version,
	 * so after a shorter tap this stops the sprint that has just started.
	 */
	private static final int SNEAK_TAP_TICKS = 3;
	/**
	 * A rule that stops sprinting does so within this many watched ticks: the stop rules read the collision of the tick
	 * before, so a sprint into a wall lasts until the tick after the first move hits it.
	 */
	static final int STOP_TICKS = 2;
	/** The length of each course, in blocks. */
	private static final int LENGTH = 16;
	/** Facing east, turned 5 degrees to the south: into a wall on the south side, at less than the minor angle (8). */
	private static final float INTO_SOUTH_WALL = -85.0F;
	private static final float EAST = -90.0F;
	/** Ticks to wait after releasing the keys, until the player stands still. */
	private static final int SETTLE_TICKS = 20;
	/** At most this many ticks to wait for something the course leads to. */
	private static final int TIMEOUT_TICKS = 100;

	private SprintScenarios() {
	}

	/**
	 * A wall on the south side of the run, with the player touching it and facing 5 degrees into it, so that every
	 * tick's movement hits it at a minor angle.
	 *
	 * @return the ticks the player kept sprinting along the wall
	 */
	static int alongWall(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-8, 0, 16);
		clear(server, start);
		fill(server, start.offset(-1, 0, 1), start.offset(LENGTH, 1, 1), "minecraft:stone");
		teleport(context, server, new Vec3(start.getX() + 0.5, start.getY(), start.getZ() + 0.7), INTO_SOUTH_WALL);
		int ticks = startSprintingAndCount(context);
		stop(context);
		return ticks;
	}

	/**
	 * Open ground: the player sneaks while sprinting.
	 *
	 * @return the ticks the player kept sprinting while sneaking
	 */
	static int sneaking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		openRun(context, server, base);
		startSprinting(context);
		context.getInput().holdKey(options -> options.keyShift);
		int ticks = countSprinting(context);
		context.getInput().releaseKey(options -> options.keyShift);
		stop(context);
		return ticks;
	}

	/**
	 * Open ground: the player draws a bow while sprinting.
	 *
	 * @return the ticks the player kept sprinting while drawing it
	 */
	static int drawingBow(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		server.runCommand("item replace entity @p hotbar.0 with minecraft:bow");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:arrow 64");
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		try {
			openRun(context, server, base);
			startSprinting(context);
			context.getInput().holdKey(options -> options.keyUse);
			int ticks = countSprinting(context);
			context.getInput().releaseKey(options -> options.keyUse);
			stop(context);
			return ticks;
		} finally {
			server.runCommand("clear @p");
		}
	}

	/**
	 * A channel of water one block deep in the ground, three blocks ahead: the player sprints into it, where the water
	 * reaches the feet but not the eyes, then stops, and tries to start sprinting again in the water with the sprint
	 * key.
	 */
	static Run intoShallowWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-8, 0, 24);
		clear(server, start);
		fill(server, start.offset(3, -1, 0), start.offset(LENGTH - 1, -1, 0), "minecraft:water");
		teleport(context, server, new Vec3(start.getX() + 0.5, start.getY(), start.getZ() + 0.5), EAST);
		startSprinting(context);
		context.waitFor(client -> client.player.isInWater(), TIMEOUT_TICKS);
		int ticks = countSprinting(context);
		stop(context);
		boolean started = tryToStart(context);
		stop(context);
		return new Run(ticks, started);
	}

	/**
	 * Open ground while blind: the player sprints, then stops and tries to start sprinting with the sprint key.
	 */
	static Run blind(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		openRun(context, server, base);
		server.runCommand("effect give @p minecraft:blindness 60 0 true");
		try {
			context.waitFor(client -> client.player.hasEffect(MobEffects.BLINDNESS), TIMEOUT_TICKS);
			int ticks = startSprintingAndCount(context);
			stop(context);
			boolean started = tryToStart(context);
			stop(context);
			return new Run(ticks, started);
		} finally {
			server.runCommand("effect clear @p minecraft:blindness");
			context.waitFor(client -> !client.player.hasEffect(MobEffects.BLINDNESS), TIMEOUT_TICKS);
		}
	}

	/**
	 * Open ground: the player jumps and double-taps forward in the air, and then, standing, double-taps forward with a
	 * tap of backward between the two taps, and with a tap of sneak and a tick at rest, and without that tick. Then the
	 * player walks while drawing a bow, lets go of it, and taps forward once, and walks while tapping sneak twice.
	 */
	static DoubleTaps doubleTaps(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		openRun(context, server, base);
		tap(context, options -> options.keyJump);
		context.waitFor(client -> !client.player.onGround(), TIMEOUT_TICKS);
		tap(context, options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		boolean inAir = context.computeOnClient(client -> client.player.isSprinting() && !client.player.onGround());
		stop(context);

		openRun(context, server, base);
		tap(context, options -> options.keyUp);
		tap(context, options -> options.keyDown);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		boolean acrossBackward = context.computeOnClient(client -> client.player.isSprinting());
		stop(context);

		openRun(context, server, base);
		tap(context, options -> options.keyUp);
		tap(context, options -> options.keyShift);
		// The crouching pose lasts one more tick, and no sprint starts from it, in either version.
		context.waitTick();
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		boolean acrossSneak = context.computeOnClient(client -> client.player.isSprinting());
		stop(context);

		openRun(context, server, base);
		tap(context, options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SNEAK_TAP_TICKS);
		context.getInput().releaseKey(options -> options.keyShift);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		boolean asSneakEnds = context.computeOnClient(client -> client.player.isSprinting());
		stop(context);

		openRun(context, server, base);
		CombatScenarios.holdItem(context, server, "minecraft:bow");
		server.runCommand("give @p minecraft:arrow");
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitFor(client -> client.player.isUsingItem(), TIMEOUT_TICKS);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyUp);
		context.waitTick();
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		boolean afterItem = context.computeOnClient(client -> client.player.isSprinting());
		stop(context);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		server.runCommand("clear @p");

		openRun(context, server, base);
		context.getInput().holdKey(options -> options.keyUp);
		// Pressing forward is a tap itself, so wait until it is too old to count.
		context.waitTicks(10);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SNEAK_TAP_TICKS);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(2);
		check(!context.computeOnClient(client -> client.player.isSprinting()), "tapping sneak once should not start sprinting");
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SNEAK_TAP_TICKS);
		context.getInput().releaseKey(options -> options.keyShift);
		int releasingSneak = countSprinting(context);
		stop(context);
		return new DoubleTaps(inAir, acrossBackward, acrossSneak, asSneakEnds, afterItem, releasingSneak);
	}

	/**
	 * Whether double-tapping forward started sprinting in the air, and on the ground across a tap of backward, across a tap
	 * of sneak, and in the tick sneak was let go; whether a single tap did right after an item's use; and in how many of the
	 * {@value #WATCHED_TICKS} ticks after tapping sneak twice the player sprinted, from the one in which it was let go.
	 */
	record DoubleTaps(boolean inAir, boolean acrossBackward, boolean acrossSneak, boolean asSneakEnds, boolean afterItem,
			int releasingSneak) {
	}

	/** Whether the player sprints right after letting go of sneak while holding forward and the sprint key. */
	static boolean sprintsOnRelease(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		openRun(context, server, base);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(SETTLE_TICKS);
		check(!context.computeOnClient(client -> client.player.isSprinting()), "the player should not start sprinting while sneaking");
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTick();
		boolean sprinting = context.computeOnClient(client -> client.player.isSprinting());
		context.getInput().releaseKey(options -> options.keySprint);
		stop(context);
		return sprinting;
	}

	/**
	 * A platform high above the run: the player starts sprinting with a short press of the sprint key and keeps running in a
	 * circle with forward held.
	 *
	 * @return how many ticks the sprint lasts, or {@code limit} if it lasts at least as long
	 */
	static int sprintLength(final ClientGameTestContext context, final TestServerContext server, final BlockPos base, final int limit) {
		BlockPos center = base.offset(-8, 20, 20);
		fill(server, center.offset(-8, -1, -8), center.offset(8, -1, 8), "minecraft:stone");
		// Sprinting this long costs food, which creative players do not need.
		server.runCommand("gamemode creative @p");
		teleport(context, server, Vec3.atBottomCenterOf(center.north(3)), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTick();
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTick();
		context.getInput().releaseKey(options -> options.keySprint);
		int ticks = 0;
		while (ticks < limit && context.computeOnClient(client -> client.player.isSprinting())) {
			ticks++;
			context.runOnClient(client -> client.player.setYRot(client.player.getYRot() + CIRCLE_TURN));
			context.waitTick();
		}
		check(context.computeOnClient(client -> client.player.onGround() && client.player.getY() == center.getY()),
				"the player should still run on the platform");
		stop(context);
		openRun(context, server, base);
		fill(server, center.offset(-8, -1, -8), center.offset(8, -1, 8), "minecraft:air");
		server.runCommand("gamemode survival @p");
		return ticks;
	}

	/** Open ground: in how many ticks the player sprints whose sprint has {@code left} ticks left, while holding the keys. */
	static int sprintingAtLimit(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int left, final boolean holdSprint) {
		openRun(context, server, base);
		startSprinting(context);
		if (holdSprint) {
			context.getInput().holdKey(options -> options.keySprint);
		}
		int ticks = countAtLimit(context, left);
		context.getInput().releaseKey(options -> options.keySprint);
		stop(context);
		return ticks;
	}

	/** In how many of the next ticks the player sprints whose sprint has {@code left} ticks left. */
	static int countAtLimit(final ClientGameTestContext context, final int left) {
		context.runOnClient(client -> ((SprintTimer) client.player).version$setSprintTicksLeft(left));
		return countSprinting(context);
	}

	/** How fast the player flies east, high above the run, after sprinting for two seconds, in blocks per tick. */
	static double flyingSpeed(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		server.runCommand("gamemode creative @p");
		teleport(context, server, Vec3.atBottomCenterOf(base.offset(-8, 20, 20)), EAST);
		context.runOnClient(client -> {
			client.player.getAbilities().flying = true;
			client.player.onUpdateAbilities();
		});
		try {
			context.getInput().holdKey(options -> options.keyUp);
			context.runOnClient(client -> client.player.setSprinting(true));
			context.waitTicks(40);
			return context.computeOnClient(client -> client.player.isSprinting() && client.player.getAbilities().flying
					? client.player.position().subtract(client.player.oldPosition()).horizontalDistance() : 0.0);
		} finally {
			stop(context);
			openRun(context, server, base);
			server.runCommand("gamemode survival @p");
			context.waitFor(client -> !client.player.getAbilities().flying && client.player.onGround(), TIMEOUT_TICKS);
		}
	}

	/** Holds a key for one tick and releases it for one. */
	private static void tap(final ClientGameTestContext context, final Function<Options, KeyMapping> key) {
		context.getInput().holdKey(key);
		context.waitTick();
		context.getInput().releaseKey(key);
		context.waitTick();
	}

	/** How long a sprint lasted, and whether the player could start sprinting again afterwards. */
	record Run(int sprintingTicks, boolean started) {
	}

	private static void openRun(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(-8, 0, 20);
		clear(server, start);
		teleport(context, server, new Vec3(start.getX() + 0.5, start.getY(), start.getZ() + 0.5), EAST);
	}

	/** Holds forward and makes the player sprint, then waits three ticks so that the sprint is underway. */
	private static void startSprinting(final ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(true));
		context.waitTicks(3);
	}

	/** Holds forward, makes the player sprint, and counts the ticks the player keeps sprinting from then on. */
	private static int startSprintingAndCount(final ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(true));
		return countSprinting(context);
	}

	private static int countSprinting(final ClientGameTestContext context) {
		int ticks = 0;
		for (int tick = 0; tick < WATCHED_TICKS; tick++) {
			context.waitTick();
			if (context.computeOnClient(client -> client.player.isSprinting())) {
				ticks++;
			}
		}
		return ticks;
	}

	/** Holds forward and the sprint key for a few ticks, from standing still, and returns whether that started sprinting. */
	private static boolean tryToStart(final ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(3);
		boolean started = context.computeOnClient(client -> client.player.isSprinting());
		context.getInput().releaseKey(options -> options.keySprint);
		return started;
	}

	/** Releases forward, stops sprinting, and waits until the player stands still. */
	private static void stop(final ClientGameTestContext context) {
		context.getInput().releaseKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(false));
		context.waitTicks(SETTLE_TICKS);
	}

	/** Clears the run and the space beside it, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos start) {
		fill(server, start.offset(-2, 0, -2), start.offset(LENGTH + 1, 3, 2), "minecraft:air");
	}
}
