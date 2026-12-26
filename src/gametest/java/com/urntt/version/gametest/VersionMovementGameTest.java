package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.SprintScenarios.DoubleTaps;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the movement features in a singleplayer world, each in both of its versions. The integrated server follows
 * the host, so its own check of the player's movement applies the same rules.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionMovementGameTest implements FabricClientGameTest {
	/** Vanilla's standing and crouching dimensions ({@code Avatar.POSES}), and 1.8.9's sneaking eye height. */
	static final double STANDING_HEIGHT = 1.8F;
	static final double STANDING_EYES = 1.62F;
	static final double CROUCHING_HEIGHT = 1.5F;
	static final double CROUCHING_EYES = 1.27F;
	static final double SWIMMING_HEIGHT = 0.6F;
	static final double SWIMMING_EYES = 0.4F;
	static final double SNEAKING_EYES_1_8_9 = 1.62F - 0.08F;
	/** The current game's fall damage from 11.5 blocks: the fall distance less 3 blocks, rounded down. */
	private static final float FALL_DAMAGE_THROUGH_WATER = 10.0F;
	/** The current game's fall damage from 13.5 blocks: the fall distance less 3 blocks, rounded down. */
	private static final float FALL_DAMAGE_PAST_COBWEB = 10.0F;
	/** How long 1.8.9's sprint lasted, and how much of that is left when the tests watch its end. */
	private static final int SPRINT_TICKS_1_8_9 = 600;
	private static final int TICKS_LEFT = 3;
	/** What sneaking leaves of the input. */
	private static final double SNEAKING_INPUT = 0.3;
	/** What one soul sand block multiplies the horizontal speed by. */
	private static final double SOUL_SAND_FACTOR = 0.4;
	/** A block 9/16 high: between 1.7.10's step height of 0.5 and the later one of 0.6. */
	private static final String BLOCK_ABOVE_HALF = "minecraft:stonecutter";

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);

			checkCollisionOrder(context, server, base);
			checkStepUp(context, server, base);
			checkSneakEdge(context, server, base);
			checkMovementBlock(context, server, base);
			checkLadderJump(context, server, base);
			checkPositionPackets(context, server, base);
			checkSprintWalls(context, server, base);
			checkSprintSlowInput(context, server, base);
			checkSprintBlindWater(context, server, base);
			checkSprintStart(context, server, base);
			checkFlySprint(context, server, base);
			checkSprintLimit(context, server, base);
			checkSneakSlowdown(context, server, base);
			checkSneakingShape(context, server);
			checkSneakingGap(context, server, base);
			checkPoses(context, server, base);
			checkWaterSinking(context, server, base);
			checkDiving(context, server, base);
			checkWaterSprintDrag(context, server, base);
			checkWaterCurrent(context, server, base);
			checkWaterLadder(context, server, base);
			checkFluidBox(context, server, base);
			checkFluidJump(context, server, base);
			checkFluidLedge(context, server, base);
			checkLavaMovement(context, server, base);
			checkLavaCurrent(context, server, base);
			checkSoulSand(context, server, base);
			checkSlimeBounce(context, server, base);
			checkWaterFall(context, server, base);
			checkFallDamage(context, server, base);
			checkBlockPath(context, server, base);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkCollisionOrder(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		Vec3 current = MovementScenarios.cornerMove(context, server, base);
		LOGGER.info("Corner move with the current collision order: {}", current);
		checkClose(current.x, 0.1, "the X movement into the corner with the current order (Z first)");
		checkClose(current.z, 0.5, "the Z movement into the corner with the current order (Z first)");

		setVersion(context, Features.COLLISION_ORDER, GameVersion.V1_8_9);
		Vec3 old = MovementScenarios.cornerMove(context, server, base);
		LOGGER.info("Corner move with 1.8.9's collision order: {}", old);
		checkClose(old.x, 0.3, "the X movement into the corner with 1.8.9's order (X first)");
		checkClose(old.z, 0.1, "the Z movement into the corner with 1.8.9's order (X first)");
		setVersion(context, Features.COLLISION_ORDER, GameVersion.CURRENT);
	}

	private static void checkStepUp(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = MovementScenarios.landingStep(context, server, base);
		LOGGER.info("Height after landing next to a wall with the current step-up: {}", current);
		checkClose(current, 0.0, "the height after landing next to a full block with the current step-up");

		setVersion(context, Features.STEP_UP, GameVersion.V1_8_9);
		double old = MovementScenarios.landingStep(context, server, base);
		LOGGER.info("Height after landing next to a wall with 1.8.9's step-up: {}", old);
		checkClose(old, 1.0, "the height after landing next to a full block with 1.8.9's step-up (on top of it)");
		context.waitTicks(20);
		double settled = context.computeOnClient(client -> client.player.getY()) - base.getY();
		check(Math.abs(settled - 1.0) < 1.0E-6, "the integrated server, which follows the host, should accept the step, "
				+ "but the player ended at " + settled);
		double tallOld = MovementScenarios.moveInto(context, server, base, BLOCK_ABOVE_HALF, 0.0, -0.1);
		LOGGER.info("Height after walking into a block 9/16 high with 1.8.9's step-up: {}", tallOld);
		checkClose(tallOld, 9.0 / 16.0, "the height after walking into a block 9/16 high with 1.8.9's step-up");

		setVersion(context, Features.STEP_UP, GameVersion.V1_7_10);
		double tall = MovementScenarios.moveInto(context, server, base, BLOCK_ABOVE_HALF, 0.0, -0.1);
		double slab = MovementScenarios.moveInto(context, server, base, "minecraft:stone_slab", 0.0, -0.1);
		double lowLanding = MovementScenarios.landingStep(context, server, base);
		double highLanding = MovementScenarios.moveInto(context, server, base, "minecraft:stone", 0.52, -0.55);
		LOGGER.info("Heights with 1.7.10's step-up after walking into a block 9/16 high: {}, into a slab: {}, and after landing next "
				+ "to a wall from 0.45: {}, and from 0.52: {}", tall, slab, lowLanding, highLanding);
		checkClose(tall, 0.0, "the height after walking into a block 9/16 high with 1.7.10's step-up (half a block at most)");
		checkClose(slab, 0.5, "the height after walking into a slab with 1.7.10's step-up");
		checkClose(lowLanding, 0.0, "the height after landing next to a full block from 0.45 with 1.7.10's step-up");
		checkClose(highLanding, 1.0, "the height after landing next to a full block from 0.52 with 1.7.10's step-up (on top of it)");
		setVersion(context, Features.STEP_UP, GameVersion.CURRENT);
	}

	private static void checkSneakEdge(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		MovementScenarios.Heights current = MovementScenarios.sneakOffEdge(context, server, base);
		LOGGER.info("Height after sneaking towards a 0.625 block drop with the current edge rule: {}", current);
		checkClose(current.client(), 1.0, "the height after sneaking towards a 0.625 block drop with the current rule (still on the step)");

		setVersion(context, Features.SNEAK_EDGE, GameVersion.V1_8_9);
		MovementScenarios.Heights old = MovementScenarios.sneakOffEdge(context, server, base);
		LOGGER.info("Height after sneaking towards a 0.625 block drop with 1.8.9's edge rule: {}", old);
		check(old.client() < 0.5, "with 1.8.9's rule a sneaking player should walk down the 0.625 block drop, but stayed at " + old);
		check(old.server() < 0.5, "the integrated server, which follows the host, should accept the walk down, but kept " + old);
		setVersion(context, Features.SNEAK_EDGE, GameVersion.CURRENT);
	}

	private static void checkMovementBlock(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = MovementScenarios.iceEdgeSlide(context, server, base);
		LOGGER.info("Slide along an ice edge with the current ground block: {}", current);
		check(current > 2.5, "with the current rule the ice should carry the player far, but the slide was " + current);

		setVersion(context, Features.MOVEMENT_BLOCK, GameVersion.V1_8_9);
		double old = MovementScenarios.iceEdgeSlide(context, server, base);
		LOGGER.info("Slide along an ice edge with 1.8.9's ground block: {}", old);
		check(old < 1.5, "with 1.8.9's rule the block under the center should stop the player soon, but the slide was " + old);
		setVersion(context, Features.MOVEMENT_BLOCK, GameVersion.CURRENT);
	}

	private static void checkLadderJump(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = MovementScenarios.ladderJump(context, server, base);
		LOGGER.info("Highest point holding jump on a ladder with the current rule: {}", current);
		check(current > 3.0, "with the current rule holding jump should climb the ladder, but the player only reached " + current);

		setVersion(context, Features.LADDER_JUMP, GameVersion.V1_8_9);
		double old = MovementScenarios.ladderJump(context, server, base);
		LOGGER.info("Highest point holding jump on a ladder with 1.8.9's rule: {}", old);
		check(old < 1.6, "with 1.8.9's rule holding jump should not climb, but the player reached " + old);
		setVersion(context, Features.LADDER_JUMP, GameVersion.CURRENT);
	}

	private static void checkPositionPackets(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = MovementScenarios.smallMove(context, server, base);
		LOGGER.info("Server's lag behind a 0.02 block move with the current threshold: {}", current);
		checkClose(current, 0.0, "the server's distance from the client after a 0.02 block move with the current threshold");

		setVersion(context, Features.POSITION_PACKETS, GameVersion.V1_8_9);
		double old = MovementScenarios.smallMove(context, server, base);
		LOGGER.info("Server's lag behind a 0.02 block move with 1.8.9's threshold: {}", old);
		checkClose(old, 0.02, "the server's distance from the client after a 0.02 block move with 1.8.9's threshold");
		setVersion(context, Features.POSITION_PACKETS, GameVersion.CURRENT);
	}

	private static void checkSprintWalls(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		int current = SprintScenarios.alongWall(context, server, base);
		LOGGER.info("Ticks sprinting along a wall at 5 degrees with the current rule: {} of {}", current, SprintScenarios.WATCHED_TICKS);
		check(current == SprintScenarios.WATCHED_TICKS, "with the current rule brushing a wall should not stop sprinting, "
				+ "but the player only sprinted for " + current + " ticks");

		setVersion(context, Features.SPRINT_WALLS, GameVersion.V1_8_9);
		int old = SprintScenarios.alongWall(context, server, base);
		LOGGER.info("Ticks sprinting along a wall at 5 degrees with 1.8.9's rule: {} of {}", old, SprintScenarios.WATCHED_TICKS);
		check(old <= SprintScenarios.STOP_TICKS, "with 1.8.9's rule touching the wall should stop sprinting, but the player sprinted for " + old + " ticks");
		setVersion(context, Features.SPRINT_WALLS, GameVersion.CURRENT);
	}

	private static void checkSprintSlowInput(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		int sneaking = SprintScenarios.sneaking(context, server, base);
		int drawing = SprintScenarios.drawingBow(context, server, base);
		LOGGER.info("Ticks sprinting while sneaking and while drawing a bow with the current rule: {} and {} of {}", sneaking,
				drawing, SprintScenarios.WATCHED_TICKS);
		check(sneaking == SprintScenarios.WATCHED_TICKS, "with the current rule sneaking should not stop sprinting, but the player "
				+ "only sprinted for " + sneaking + " ticks");
		check(drawing == SprintScenarios.WATCHED_TICKS, "with the current rule drawing a bow should not stop sprinting, but the "
				+ "player only sprinted for " + drawing + " ticks");

		setVersion(context, Features.SPRINT_SLOW_INPUT, GameVersion.V1_8_9);
		int oldSneaking = SprintScenarios.sneaking(context, server, base);
		int oldDrawing = SprintScenarios.drawingBow(context, server, base);
		LOGGER.info("Ticks sprinting while sneaking and while drawing a bow with 1.8.9's rule: {} and {} of {}", oldSneaking,
				oldDrawing, SprintScenarios.WATCHED_TICKS);
		check(oldSneaking <= SprintScenarios.STOP_TICKS, "with 1.8.9's rule sneaking should stop sprinting, but the player sprinted for " + oldSneaking
				+ " ticks");
		check(oldDrawing <= SprintScenarios.STOP_TICKS, "with 1.8.9's rule drawing a bow should stop sprinting, but the player sprinted for " + oldDrawing
				+ " ticks");
		setVersion(context, Features.SPRINT_SLOW_INPUT, GameVersion.CURRENT);
	}

	private static void checkSprintBlindWater(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		SprintScenarios.Run water = SprintScenarios.intoShallowWater(context, server, base);
		SprintScenarios.Run blind = SprintScenarios.blind(context, server, base);
		LOGGER.info("Sprinting into shallow water and while blind with the current rule: {} and {}", water, blind);
		check(water.sprintingTicks() <= SprintScenarios.STOP_TICKS, "with the current rule shallow water should stop sprinting, but the player sprinted "
				+ "for " + water.sprintingTicks() + " ticks");
		check(!water.started(), "with the current rule the player should not start sprinting in shallow water");
		check(blind.sprintingTicks() <= SprintScenarios.STOP_TICKS, "with the current rule blindness should stop sprinting, but the player sprinted for "
				+ blind.sprintingTicks() + " ticks");
		check(!blind.started(), "with the current rule a blind player should not start sprinting");

		setVersion(context, Features.SPRINT_BLIND_WATER, GameVersion.V1_8_9);
		SprintScenarios.Run oldWater = SprintScenarios.intoShallowWater(context, server, base);
		SprintScenarios.Run oldBlind = SprintScenarios.blind(context, server, base);
		LOGGER.info("Sprinting into shallow water and while blind with 1.8.9's rule: {} and {}", oldWater, oldBlind);
		check(oldWater.sprintingTicks() == SprintScenarios.WATCHED_TICKS, "with 1.8.9's rule shallow water should not stop "
				+ "sprinting, but the player only sprinted for " + oldWater.sprintingTicks() + " ticks");
		check(oldWater.started(), "with 1.8.9's rule the player should start sprinting in shallow water");
		check(oldBlind.sprintingTicks() == SprintScenarios.WATCHED_TICKS, "with 1.8.9's rule blindness should not stop "
				+ "sprinting, but the player only sprinted for " + oldBlind.sprintingTicks() + " ticks");
		check(!oldBlind.started(), "with 1.8.9's rule blindness should still keep the player from starting to sprint");
		setVersion(context, Features.SPRINT_BLIND_WATER, GameVersion.CURRENT);
	}

	/** The double tap goes by the keys, so when sneaking slows the player makes no difference. */
	private static void checkSprintStart(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		for (GameVersion slowdown : List.of(GameVersion.CURRENT, GameVersion.V1_8_9)) {
			setVersion(context, Features.SNEAK_SLOWDOWN, slowdown);
			checkDoubleTaps(context, server, base, GameVersion.CURRENT, new DoubleTaps(true, false, false, false, false, 0));
			checkDoubleTaps(context, server, base, GameVersion.V1_8_9, new DoubleTaps(false, true, true, false, true, 0));
			checkDoubleTaps(context, server, base, GameVersion.V1_7_10,
					new DoubleTaps(false, true, true, true, true, SprintScenarios.WATCHED_TICKS));
		}
		setVersion(context, Features.SNEAK_SLOWDOWN, GameVersion.CURRENT);
	}

	private static void checkDoubleTaps(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final GameVersion version, final DoubleTaps expected) {
		setVersion(context, Features.SPRINT_START, version);
		DoubleTaps taps = SprintScenarios.doubleTaps(context, server, base);
		setVersion(context, Features.SPRINT_START, GameVersion.CURRENT);
		String rules = "the double tap of " + version.displayName() + " and the sneaking slowdown of "
				+ TestSupport.clientVersion(context, Features.SNEAK_SLOWDOWN).displayName();
		LOGGER.info("What starts sprinting with {}: {}", rules, taps);
		check(taps.equals(expected), "with " + rules + " sprinting should start for " + expected + ", but started for " + taps);
	}

	private static void checkFlySprint(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = SprintScenarios.flyingSpeed(context, server, base);
		LOGGER.info("Speed of sprinting while flying with the current rule: {}", current);
		setVersion(context, Features.FLY_SPRINT, GameVersion.V1_7_10);
		double old = SprintScenarios.flyingSpeed(context, server, base);
		LOGGER.info("Speed of sprinting while flying with 1.7.10's rule: {}", old);
		check(old > 0.2, "with 1.7.10's rule the player should fly, but moved by " + old + " per tick");
		check(Math.abs(current / old - 2.0) < 0.01, "sprinting should double the flying speed now but not in 1.7.10, but was "
				+ current + " and " + old);
		setVersion(context, Features.FLY_SPRINT, GameVersion.CURRENT);
	}

	private static void checkSprintLimit(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		int current = SprintScenarios.sprintingAtLimit(context, server, base, TICKS_LEFT, false);
		setVersion(context, Features.SPRINT_LIMIT, GameVersion.V1_8_9);
		int length = SprintScenarios.sprintLength(context, server, base, SPRINT_TICKS_1_8_9 + 20);
		int old = SprintScenarios.sprintingAtLimit(context, server, base, TICKS_LEFT, false);
		int withKey = SprintScenarios.sprintingAtLimit(context, server, base, TICKS_LEFT, true);
		int swimming = FluidScenarios.swimmingAtLimit(context, server, base, TICKS_LEFT);
		setVersion(context, Features.SPRINT_LIMIT, GameVersion.CURRENT);
		LOGGER.info("A sprint of 1.8.9 lasts {} ticks. Of {} ticks from {} before the end of the time, the player sprints {} now, {} with "
				+ "1.8.9, {} with the sprint key held, and {} while swimming", length, SprintScenarios.WATCHED_TICKS, TICKS_LEFT, current,
				old, withKey, swimming);
		check(length == SPRINT_TICKS_1_8_9, "a sprint of 1.8.9 should last " + SPRINT_TICKS_1_8_9 + " ticks, but lasted " + length);
		check(current == SprintScenarios.WATCHED_TICKS, "now a sprint should not end on its own, but it ended after " + current + " ticks");
		check(old == TICKS_LEFT - 1, "with 1.8.9 a sprint should end when its time is up, but it went on for " + old + " ticks");
		check(withKey == SprintScenarios.WATCHED_TICKS, "with 1.8.9 a held sprint key should start the next sprint at once, but the "
				+ "player sprinted for " + withKey + " ticks");
		check(swimming == SprintScenarios.WATCHED_TICKS, "with 1.8.9 swimming should take no time off, but the player swam for "
				+ swimming + " ticks");
	}

	private static void checkSneakSlowdown(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		PoseScenarios.Slowdown current = PoseScenarios.slowdown(context, server, base);
		boolean currentSprint = SprintScenarios.sprintsOnRelease(context, server, base);
		setVersion(context, Features.SNEAK_SLOWDOWN, GameVersion.V1_8_9);
		PoseScenarios.Slowdown old = PoseScenarios.slowdown(context, server, base);
		boolean oldSprint = SprintScenarios.sprintsOnRelease(context, server, base);
		setVersion(context, Features.SNEAK_SLOWDOWN, GameVersion.CURRENT);
		LOGGER.info("The input left in the ticks after pressing sneak and after letting go, while flying, and under slabs, current: {}; "
				+ "1.8.9: {}", current, old);
		LOGGER.info("Sprinting in the tick sneak is let go, current: {}; 1.8.9: {}", currentSprint, oldSprint);
		checkInputs(current.walking(), List.of(1.0, SNEAKING_INPUT, SNEAKING_INPUT, 1.0), "now");
		checkClose(current.flying(), 1.0, "the input while flying and sneaking now");
		checkClose(current.underSlabs(), SNEAKING_INPUT, "the input without room to stand now");
		checkInputs(old.walking(), List.of(SNEAKING_INPUT, SNEAKING_INPUT, 1.0, 1.0), "with 1.8.9");
		checkClose(old.flying(), SNEAKING_INPUT, "the input while flying and sneaking with 1.8.9");
		checkClose(old.underSlabs(), SNEAKING_INPUT, "the input without room to stand with 1.8.9");
		check(!currentSprint, "now sprinting should start a tick after letting go of sneak, not in the same one");
		check(oldSprint, "with 1.8.9 sprinting should start in the tick sneak is let go");
	}

	private static void checkInputs(final List<Double> actual, final List<Double> expected, final String version) {
		for (int tick = 0; tick < expected.size(); tick++) {
			check(Math.abs(actual.get(tick) - expected.get(tick)) < 1.0E-5, "the input in the ticks after pressing sneak and after letting "
					+ "go " + version + " should be " + expected + ", but was " + actual);
		}
	}

	private static void checkSneakingShape(final ClientGameTestContext context, final TestServerContext server) {
		PoseScenarios.Shape current = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking with the current eye height and box: {}", current);
		checkShape(current, Pose.CROUCHING, false, CROUCHING_HEIGHT, CROUCHING_EYES, "sneaking with the current eye height and box");

		setVersion(context, Features.SNEAK_EYE, GameVersion.V1_8_9);
		PoseScenarios.Shape eyes = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking with 1.8.9's eye height and the current box: {}", eyes);
		checkShape(eyes, Pose.CROUCHING, false, CROUCHING_HEIGHT, SNEAKING_EYES_1_8_9, "sneaking with 1.8.9's eye height");

		setVersion(context, Features.SNEAK_BOX, GameVersion.V1_8_9);
		PoseScenarios.Shape both = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking with 1.8.9's eye height and box: {}", both);
		checkShape(both, Pose.CROUCHING, false, STANDING_HEIGHT, SNEAKING_EYES_1_8_9, "sneaking with 1.8.9's eye height and box");

		setVersion(context, Features.SNEAK_BOX, GameVersion.CURRENT);

		setVersion(context, Features.SNEAK_EYE, GameVersion.V1_7_10);
		PoseScenarios.Shape oldest = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking with 1.7.10's eye height and the current box: {}", oldest);
		checkClose(oldest.client().eyes(), SNEAKING_EYES_1_8_9, "the client's eye height while sneaking with 1.7.10's eyes");
		checkClose(oldest.server().eyes(), STANDING_EYES, "the server's eye height while sneaking with 1.7.10's eyes");
		checkClose(oldest.client().height(), CROUCHING_HEIGHT, "the client's box height while sneaking with 1.7.10's eyes");
		setVersion(context, Features.SNEAK_EYE, GameVersion.CURRENT);
	}

	private static void checkSneakingGap(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = PoseScenarios.sneakUnderSlabs(context, server, base);
		LOGGER.info("How far a sneaking player got under slabs 1.5 blocks high with the current box: {}", current);
		check(current > 1.0, "with the current box a sneaking player should fit under the slabs, but only got " + current + " under them");

		setVersion(context, Features.SNEAK_BOX, GameVersion.V1_8_9);
		double old = PoseScenarios.sneakUnderSlabs(context, server, base);
		LOGGER.info("How far a sneaking player got under slabs 1.5 blocks high with 1.8.9's box: {}", old);
		check(Math.abs(old) < 1.0E-3, "with 1.8.9's box a sneaking player should stop at the slabs, but got " + old + " under them");
		setVersion(context, Features.SNEAK_BOX, GameVersion.CURRENT);
	}

	private static void checkPoses(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		PoseScenarios.Shape water = PoseScenarios.sprintUnderWater(context, server, base);
		PoseScenarios.Shape tunnel = PoseScenarios.inLowTunnel(context, server, base);
		LOGGER.info("Sprinting under water and in a tunnel one block high with the current poses: {} and {}", water, tunnel);
		checkShape(water, Pose.SWIMMING, true, SWIMMING_HEIGHT, SWIMMING_EYES, "sprinting under water with the current poses");
		checkShape(tunnel, Pose.SWIMMING, false, SWIMMING_HEIGHT, SWIMMING_EYES, "in a tunnel one block high with the current poses");

		setVersion(context, Features.POSES, GameVersion.V1_8_9);
		PoseScenarios.Shape oldWater = PoseScenarios.sprintUnderWater(context, server, base);
		PoseScenarios.Shape oldTunnel = PoseScenarios.inLowTunnel(context, server, base);
		LOGGER.info("Sprinting under water and in a tunnel one block high with 1.8.9's poses: {} and {}", oldWater, oldTunnel);
		checkShape(oldWater, Pose.STANDING, false, STANDING_HEIGHT, STANDING_EYES, "sprinting under water with 1.8.9's poses");
		checkShape(oldTunnel, Pose.STANDING, false, STANDING_HEIGHT, STANDING_EYES, "in a tunnel one block high with 1.8.9's poses");
		setVersion(context, Features.POSES, GameVersion.CURRENT);
	}

	private static void checkWaterSinking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.sinkingSpeed(context, server, base);
		LOGGER.info("Speed sinking in deep water with the current rule: {}", current);
		check(current < -0.02 && current > -0.03, "with the current rule a player should sink at about 0.025 blocks a tick, "
				+ "but the vertical speed was " + current);

		setVersion(context, Features.WATER_SINKING, GameVersion.V1_8_9);
		double old = FluidScenarios.sinkingSpeed(context, server, base);
		LOGGER.info("Speed sinking in deep water with 1.8.9's rule: {}", old);
		check(old < -0.09 && old > -0.1, "with 1.8.9's rule a player should sink at about 0.1 blocks a tick, but the "
				+ "vertical speed was " + old);
		setVersion(context, Features.WATER_SINKING, GameVersion.CURRENT);
	}

	private static void checkDiving(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.divingSpeed(context, server, base);
		setVersion(context, Features.WATER_DESCEND, GameVersion.V1_8_9);
		double old = FluidScenarios.divingSpeed(context, server, base);
		setVersion(context, Features.WATER_DESCEND, GameVersion.CURRENT);
		LOGGER.info("Speed sinking in deep water while sneaking, current: {}; 1.8.9: {}", current, old);
		check(current < -0.17 && current > -0.19, "the sneak key should pull the player down at about 0.18 blocks a tick now, "
				+ "but the vertical speed was " + current);
		check(old < -0.02 && old > -0.03, "with 1.8.9 the player should only sink, at about 0.025 blocks a tick, but the "
				+ "vertical speed was " + old);
	}

	/** How high the player bounces who falls 5 blocks: what the bounces of both versions make of it, calculated tick by tick. */
	private static void checkSlimeBounce(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spot = base.offset(-8, 0, -12);
		double current = FluidScenarios.bounceOnSlime(context, server, spot, 5.0, false);
		double currentSneaking = FluidScenarios.bounceOnSlime(context, server, spot, 5.0, true);
		setVersion(context, Features.SLIME_BOUNCE, GameVersion.V1_8_9);
		double old = FluidScenarios.bounceOnSlime(context, server, spot, 5.0, false);
		double oldSneaking = FluidScenarios.bounceOnSlime(context, server, spot, 5.0, true);
		setVersion(context, Features.SLIME_BOUNCE, GameVersion.CURRENT);
		LOGGER.info("How high the player bounces off slime after 5 blocks, current: {}, sneaking {}; 1.8.9: {}, sneaking {}", current,
				currentSneaking, old, oldSneaking);
		check(Math.abs(current - 3.623) < 1.0E-3 && Math.abs(old - 3.529) < 1.0E-3, "the player should bounce 3.623 blocks high now and "
				+ "3.529 with 1.8.9, but bounced " + current + " and " + old);
		check(currentSneaking < 1.0E-6 && oldSneaking < 1.0E-6, "a sneaking player should not bounce, but bounced " + currentSneaking
				+ " now and " + oldSneaking + " with 1.8.9");
	}

	private static void checkWaterSprintDrag(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		// Without 1.8.9's poses a player sprinting under water swims, which moves differently.
		setVersion(context, Features.POSES, GameVersion.V1_8_9);
		double current = FluidScenarios.sprintingSpeed(context, server, base);
		LOGGER.info("Speed sprinting under water with the current drag: {}", current);
		check(current > 0.12, "with the current drag a sprinting player should reach about 0.14 blocks a tick, but the "
				+ "speed was " + current);

		setVersion(context, Features.WATER_SPRINT_DRAG, GameVersion.V1_8_9);
		double old = FluidScenarios.sprintingSpeed(context, server, base);
		LOGGER.info("Speed sprinting under water with 1.8.9's drag: {}", old);
		check(old > 0.07 && old < 0.085, "with 1.8.9's drag a sprinting player should reach about 0.078 blocks a tick, like "
				+ "walking, but the speed was " + old);
		setVersion(context, Features.WATER_SPRINT_DRAG, GameVersion.CURRENT);
		setVersion(context, Features.POSES, GameVersion.CURRENT);
	}

	private static void checkWaterCurrent(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.pushedByCurrent(context, server, base);
		LOGGER.info("Distance pushed by shallow flowing water with the current rule: {}", current);
		check(current > 0.1, "with the current rule shallow flowing water should push the player, but it only pushed " + current);

		setVersion(context, Features.WATER_CURRENT, GameVersion.V1_8_9);
		double old = FluidScenarios.pushedByCurrent(context, server, base);
		LOGGER.info("Distance pushed by shallow flowing water with 1.8.9's rule: {}", old);
		check(old > current * 2.5, "with 1.8.9's rule shallow flowing water should push the player about three times as far "
				+ "as the current rule's " + current + ", but it pushed " + old);
		setVersion(context, Features.WATER_CURRENT, GameVersion.CURRENT);

		// With 1.8.9's fluid box, water below the feet counts. Its flow has no height above the feet to be scaled by,
		// so only 1.8.9's rule, which does not scale flows, lets it push.
		setVersion(context, Features.FLUID_BOX, GameVersion.V1_8_9);
		double scaled = FluidScenarios.pushedFromBelowFeet(context, server, base);
		LOGGER.info("Distance pushed by water below the feet with 1.8.9's fluid box and the current rule: {}", scaled);
		check(Math.abs(scaled) < 1.0E-3, "with the current rule water below the feet should not push the player, but it "
				+ "pushed " + scaled);
		setVersion(context, Features.WATER_CURRENT, GameVersion.V1_8_9);
		double whole = FluidScenarios.pushedFromBelowFeet(context, server, base);
		LOGGER.info("Distance pushed by water below the feet with 1.8.9's fluid box and 1.8.9's rule: {}", whole);
		check(whole > 0.03, "with 1.8.9's rule water below the feet should push the player off it, but it only pushed " + whole);
		setVersion(context, Features.WATER_CURRENT, GameVersion.CURRENT);
		setVersion(context, Features.FLUID_BOX, GameVersion.CURRENT);
	}

	private static void checkWaterLadder(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.climbedInWater(context, server, base);
		LOGGER.info("Highest point walking into ladders under water with the current rule: {}", current);
		check(current > 2.0, "with the current rule a player should climb the ladders under water, but only reached " + current);

		setVersion(context, Features.WATER_LADDER, GameVersion.V1_8_9);
		double old = FluidScenarios.climbedInWater(context, server, base);
		LOGGER.info("Highest point walking into ladders under water with 1.8.9's rule: {}", old);
		check(old < 0.1, "with 1.8.9's rule a player should not climb ladders under water, but reached " + old);
		setVersion(context, Features.WATER_LADDER, GameVersion.CURRENT);
	}

	private static void checkFluidBox(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		FluidScenarios.Edges current = FluidScenarios.atFluidEdges(context, server, base);
		LOGGER.info("Fluids at the edges with the current box: {}", current);
		checkBoth(current.waterOnChest(), true, "in water on a waterlogged chest with the current box");
		checkBoth(current.lavaAtSide(), true, "in lava 0.05 blocks into the side with the current box");
		checkBoth(current.waterBelowFeet(), false, "in water beside the feet but below them with the current box");
		checkBoth(current.eyesUnderWater(), true, "under water on the bottom of a pool with the current box");

		setVersion(context, Features.FLUID_BOX, GameVersion.V1_8_9);
		FluidScenarios.Edges old = FluidScenarios.atFluidEdges(context, server, base);
		LOGGER.info("Fluids at the edges with 1.8.9's box: {}", old);
		checkBoth(old.waterOnChest(), false, "in water 0.014 blocks above the feet with 1.8.9's box");
		checkBoth(old.lavaAtSide(), false, "in lava 0.05 blocks into the side with 1.8.9's box");
		checkBoth(old.waterBelowFeet(), true, "in water beside the feet but below them with 1.8.9's box, whatever its depth");
		checkBoth(old.eyesUnderWater(), true, "under water on the bottom of a pool with 1.8.9's box, which the eyes leave");
		setVersion(context, Features.FLUID_BOX, GameVersion.CURRENT);
	}

	/** Checks that {@code sides} holds {@code expected} on the client and on the server. */
	private static void checkBoth(final FluidScenarios.Sides sides, final boolean expected, final String situation) {
		check(sides.client() == expected && sides.server() == expected, "the player should " + (expected ? "" : "not ")
				+ "be " + situation + " on both sides, but was on the client: " + sides.client() + ", on the server: "
				+ sides.server());
	}

	private static void checkFluidJump(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.inShallowWater(context, server, base, false);
		LOGGER.info("Highest point holding jump in water 0.389 blocks deep with the current rule: {}", current);
		check(current > 0.9, "with the current rule a player should jump from the ground in shallow water, but only rose "
				+ current);

		setVersion(context, Features.FLUID_JUMP, GameVersion.V1_8_9);
		double old = FluidScenarios.inShallowWater(context, server, base, false);
		LOGGER.info("Highest point holding jump in water 0.389 blocks deep with 1.8.9's rule: {}", old);
		check(old < 0.7, "with 1.8.9's rule a player should swim up in shallow water instead of jumping, but rose " + old);
		setVersion(context, Features.FLUID_JUMP, GameVersion.CURRENT);
	}

	private static void checkFluidLedge(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.inShallowWater(context, server, base, true);
		LOGGER.info("Highest point walking into a wall in shallow water with the current rule: {}", current);
		check(current < 0.05, "with the current rule a player should not be lifted at a wall without jumping, but rose " + current);

		setVersion(context, Features.FLUID_LEDGE, GameVersion.V1_8_9);
		double old = FluidScenarios.inShallowWater(context, server, base, true);
		LOGGER.info("Highest point walking into a wall in shallow water with 1.8.9's rule: {}", old);
		check(old > 0.5, "with 1.8.9's rule a player at a wall with room above should be lifted out of the water, but only "
				+ "rose " + old);
		setVersion(context, Features.FLUID_LEDGE, GameVersion.CURRENT);
	}

	private static void checkLavaMovement(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		double current = FluidScenarios.fallingInShallowLava(context, server, base);
		LOGGER.info("Vertical speed one tick after falling at 0.2 in shallow lava with the current drag: {}", current);
		checkClose(current, -0.185, "the vertical speed after falling at 0.2 in shallow lava with the current drag");

		setVersion(context, Features.LAVA_MOVEMENT, GameVersion.V1_8_9);
		double old = FluidScenarios.fallingInShallowLava(context, server, base);
		LOGGER.info("Vertical speed one tick after falling at 0.2 in shallow lava with 1.8.9's drag: {}", old);
		checkClose(old, -0.12, "the vertical speed after falling at 0.2 in shallow lava with 1.8.9's drag");
		setVersion(context, Features.LAVA_MOVEMENT, GameVersion.CURRENT);
	}

	private static void checkLavaCurrent(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double current = FluidScenarios.pushedByLava(context, server, base);
		LOGGER.info("Distance pushed by flowing lava with the current rule: {}", current);
		check(current > 0.02, "with the current rule flowing lava should push the player, but it only pushed " + current);

		setVersion(context, Features.LAVA_CURRENT, GameVersion.V1_8_9);
		double old = FluidScenarios.pushedByLava(context, server, base);
		LOGGER.info("Distance pushed by flowing lava with 1.8.9's rule: {}", old);
		check(Math.abs(old) < 1.0E-3, "with 1.8.9's rule flowing lava should not push the player, but it pushed " + old);
		setVersion(context, Features.LAVA_CURRENT, GameVersion.CURRENT);
	}

	private static void checkWaterFall(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		float current = FluidScenarios.fallingThroughWaterAbove(context, server, base);
		float currentPool = FluidScenarios.landingInShallowWater(context, server, base);
		LOGGER.info("Health lost falling through water and onto the floor of a shallow pool with the current rule: {} and {}",
				current, currentPool);
		check(current == 0.0F && currentPool == 0.0F, "with the current rule any water in the way should take away the fall, "
				+ "but the player lost " + current + " health falling through it and " + currentPool + " landing in it");

		setVersion(context, Features.WATER_FALL, GameVersion.V1_8_9);
		float old = FluidScenarios.fallingThroughWaterAbove(context, server, base);
		float oldPool = FluidScenarios.landingInShallowWater(context, server, base);
		LOGGER.info("Health lost falling through water and onto the floor of a shallow pool with 1.8.9's rule: {} and {}",
				old, oldPool);
		check(old == FALL_DAMAGE_THROUGH_WATER, "with 1.8.9's rule water only passed through should not take away the fall, "
				+ "so the player should lose " + FALL_DAMAGE_THROUGH_WATER + " health, but lost " + old);
		check(oldPool == 0.0F, "with 1.8.9's rule water the fall ends in should take it away, but the player lost " + oldPool
				+ " health");
		double oldSinking = FluidScenarios.fallWhileSinking(context, server, base);
		setVersion(context, Features.WATER_FALL, GameVersion.CURRENT);
		double currentSinking = FluidScenarios.fallWhileSinking(context, server, base);
		LOGGER.info("Fall distance while sinking in water with the current rule and with 1.8.9's: {} and {}", currentSinking, oldSinking);
		check(currentSinking == 0.0, "with the current rule there should be no fall in water, but it was " + currentSinking);
		check(oldSinking > 0.0 && oldSinking < 0.1, "with 1.8.9's rule only the last tick's move should count as a fall in water, "
				+ "but it was " + oldSinking);
	}

	/** Each landing adds a last move of half a block, which 1.8.9 left out of the fall. */
	private static void checkFallDamage(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		String current = landings(context, server, base);
		LOGGER.info("Health lost by falls of 3.5, 3.75, and 4.75 blocks with the current rule: {}", current);
		check(current.equals("0.0 0.0 1.0"), "with the current rule falls of 3.5, 3.75, and 4.75 blocks should take 0, 0, and 1 "
				+ "health, but took " + current);

		setVersion(context, Features.FALL_DAMAGE, GameVersion.V1_8_9);
		String old = landings(context, server, base);
		LOGGER.info("Health lost by falls of 3.5, 3.75, and 4.75 blocks with 1.8.9's rule: {}", old);
		check(old.equals("0.0 1.0 2.0"), "with 1.8.9's rule falls of 3.5, 3.75, and 4.75 blocks should take 0, 1, and 2 health, "
				+ "but took " + old);
		setVersion(context, Features.FALL_DAMAGE, GameVersion.CURRENT);
	}

	private static String landings(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		return MovementScenarios.landing(context, server, base, 3.0) + " " + MovementScenarios.landing(context, server, base, 3.25)
				+ " " + MovementScenarios.landing(context, server, base, 4.25);
	}

	private static void checkBlockPath(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		double currentSpeed = MovementScenarios.pastCobweb(context, server, base);
		float currentFall = MovementScenarios.fallPastCobweb(context, server, base, 10.0);
		float currentWater = FluidScenarios.fallingThroughWaterAbove(context, server, base);
		LOGGER.info("Speed a tick after passing a cobweb, and health lost falling 13.5 blocks past one and through water, "
				+ "with the current rule: {}, {}, and {}", currentSpeed, currentFall, currentWater);
		check(currentWater == 0.0F, "with the current rules the water passed through should take away the fall, but the "
				+ "player lost " + currentWater + " health");
		check(Math.abs(currentSpeed) < 1.0E-6, "with the current rule the cobweb passed through should stop the player, but "
				+ "the speed was " + currentSpeed);
		check(currentFall == 0.0F, "with the current rule the cobweb passed through should take away the fall, but the "
				+ "player lost " + currentFall + " health");

		setVersion(context, Features.BLOCK_PATH, GameVersion.V1_8_9);
		double oldSpeed = MovementScenarios.pastCobweb(context, server, base);
		float oldFall = MovementScenarios.fallPastCobweb(context, server, base, 10.0);
		LOGGER.info("Speed a tick after passing a cobweb, and health lost falling 13.5 blocks past one, with 1.8.9's rule: "
				+ "{} and {}", oldSpeed, oldFall);
		check(oldSpeed > 0.5, "with 1.8.9's rule a cobweb passed through should not slow the player, but the speed was "
				+ oldSpeed);
		check(oldFall == FALL_DAMAGE_PAST_COBWEB, "with 1.8.9's rule a cobweb passed through should not take away the fall, "
				+ "so the player should lose " + FALL_DAMAGE_PAST_COBWEB + " health, but lost " + oldFall);
		// The water a move passes through and leaves still counts as Falling Through Water decides.
		float water = FluidScenarios.fallingThroughWaterAbove(context, server, base);
		LOGGER.info("Health lost falling 13.5 blocks through water and onto dry ground with 1.8.9's rule for blocks along a "
				+ "move: {}", water);
		check(water == 0.0F, "with 1.8.9's rule for blocks along a move the water passed through should still take away the "
				+ "fall with the current rule for it, but the player lost " + water + " health");
		setVersion(context, Features.BLOCK_PATH, GameVersion.CURRENT);
	}

	private static void checkSoulSand(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		MovementScenarios.SoulSand current = MovementScenarios.alongSoulSandSeam(context, server, base);
		LOGGER.info("A second's walk along a seam of soul sand, and the speed after a tick from 0.3, with the current rule: {}",
				current);

		setVersion(context, Features.SOUL_SAND, GameVersion.V1_8_9);
		MovementScenarios.SoulSand old = MovementScenarios.alongSoulSandSeam(context, server, base);
		LOGGER.info("A second's walk along a seam of soul sand, and the speed after a tick from 0.3, with 1.8.9's rule: {}", old);
		// Each of the two rows multiplies the speed by 0.4 with 1.8.9's rule; the current rule does it once.
		check(Math.abs(old.speedAfterTick() / current.speedAfterTick() - SOUL_SAND_FACTOR) < 1.0E-3, "with 1.8.9's rule the "
				+ "speed after a tick on the seam should be 0.4 times the current rule's, but " + old + " against " + current);
		check(old.walked() < current.walked() * 0.9, "with 1.8.9's rule the player should walk less along the seam than the "
				+ "current rule's " + current.walked() + ", but walked " + old.walked());
		setVersion(context, Features.SOUL_SAND, GameVersion.CURRENT);
	}

	/**
	 * Checks the pose, swimming, box height, and eye height on both sides: the integrated server follows the host. A
	 * crawling player has the swimming pose without swimming.
	 */
	static void checkShape(final PoseScenarios.Shape shape, final Pose pose, final boolean swimming, final double height,
			final double eyes, final String situation) {
		for (PoseScenarios.Side side : new PoseScenarios.Side[] {shape.client(), shape.server()}) {
			String which = side == shape.client() ? "client" : "server";
			check(side.pose() == pose, "the " + which + "'s pose " + situation + " should be " + pose + ", got " + side.pose());
			check(side.swimming() == swimming, "the " + which + " should " + (swimming ? "" : "not ") + "swim " + situation);
			checkClose(side.height(), height, "the " + which + "'s box height " + situation);
			checkClose(side.eyes(), eyes, "the " + which + "'s eye height " + situation);
		}
	}
}
