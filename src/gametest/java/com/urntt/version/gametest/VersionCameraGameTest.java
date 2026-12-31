package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.HitResult;

/** Measures the camera features in a singleplayer world, each in both of its versions. */
@SuppressWarnings("UnstableApiUsage")
public final class VersionCameraGameTest implements FabricClientGameTest {
	/** How exactly a turn must match the mouse's movement, in degrees. */
	private static final double TURN_TOLERANCE = 1.0E-3;
	/** How far a value read back may be from the one expected, for angles in degrees and heights in blocks. */
	private static final double TOLERANCE = 1.0E-4;
	/** Degrees of yaw per unit of turn ({@code Entity.turn}). */
	private static final double YAW_PER_UNIT = 0.15;
	/** How close the cinematic camera's turn must be: the yaw is a float near 90 degrees, kept to about 8.0E-6. */
	private static final double CINEMATIC_TOLERANCE = 1.0E-5;

	private static final double STANDING_EYES = 1.62F;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);

			checkSneakCamera(context, server, base);
			checkBobPitch(context, server, base);
			checkHurtTilt(context, server, base);
			checkTargetLag(context, server, base);
			checkMouseInput(context);
			checkRawInput(context);
			checkCinematicCamera(context);
			checkBobTiming(context, server, base);
			checkWaterOverlay(context, server, base);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkCinematicCamera(final ClientGameTestContext context) {
		CameraScenarios.Cinematic current = CameraScenarios.cinematicTurn(context);
		LOGGER.info("Yaw turned by the cinematic camera with the current timing: {}", current);
		check(current.atMove() > 0.0, "with the current timing the cinematic camera should turn in the frame of the move, "
				+ "but " + current);

		setVersion(context, Features.CINEMATIC_CAMERA, GameVersion.V1_8_9);
		CameraScenarios.Cinematic old = CameraScenarios.cinematicTurn(context);
		LOGGER.info("Yaw turned by the cinematic camera with 1.8.9's timing: {}", old);
		check(old.atMove() == 0.0, "with 1.8.9's timing the cinematic camera should not turn before the next tick, but " + old);
		// The tick's step: a share of 0.05 times the sensitivity of the turn, limited to half of it; half a tick of it
		// in this frame, and 0.15 degrees per unit, as Entity.turn does.
		double sensitivity = context.computeOnClient(client -> {
			float base = client.options.sensitivity().get().floatValue() * 0.6F + 0.2F;
			return (double) (base * base * base * 8.0F);
		});
		double expected = CameraScenarios.RELATIVE_PIXELS * sensitivity * 0.05 * sensitivity * 0.5 * CameraScenarios.HALF_TICK
				* YAW_PER_UNIT;
		check(Math.abs(old.nextTick() - expected) < CINEMATIC_TOLERANCE, "with 1.8.9's timing the cinematic camera should turn "
				+ expected + " degrees halfway through the next tick, but " + old);
		setVersion(context, Features.CINEMATIC_CAMERA, GameVersion.CURRENT);
	}

	private static void checkBobTiming(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		float current = CameraScenarios.bobAfterFirstStep(context, server, base);
		LOGGER.info("View bobbing right after the first step with the current timing: {}", current);
		check(current < 1.0E-4F, "with the current timing view bobbing should still follow the speed before the step, but "
				+ "it was " + current);

		setVersion(context, Features.BOB_TIMING, GameVersion.V1_8_9);
		float old = CameraScenarios.bobAfterFirstStep(context, server, base);
		LOGGER.info("View bobbing right after the first step with 1.8.9's timing: {}", old);
		check(old > 0.01F, "with 1.8.9's timing view bobbing should follow the step's speed at once, but it was " + old);
		setVersion(context, Features.BOB_TIMING, GameVersion.CURRENT);
	}

	private static void checkWaterOverlay(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		int current = CameraScenarios.waterOverlay(context, server, base);
		setVersion(context, Features.WATER_OVERLAY, GameVersion.V1_8_9);
		int old = CameraScenarios.waterOverlay(context, server, base);
		setVersion(context, Features.WATER_OVERLAY, GameVersion.CURRENT);
		LOGGER.info("The water in front of the camera has the color {} now and {} in 1.8.9", Integer.toHexString(current), Integer.toHexString(old));
		check(ARGB.alpha(current) == 25, "26.4.1's water should have an opacity of a tenth, but its color was " + Integer.toHexString(current));
		check(ARGB.alpha(old) == 127, "1.8.9's water should have an opacity of a half, but its color was " + Integer.toHexString(old));
		check(ARGB.opaque(current) == ARGB.opaque(old) && ARGB.red(old) > 0, "both should be as bright, but " + Integer.toHexString(current)
				+ " is not as " + Integer.toHexString(old));
	}

	private static void checkSneakCamera(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CameraScenarios.Eyes current = CameraScenarios.startSneaking(context, server, base);
		LOGGER.info("Camera height and eye height when sneaking starts, with the current camera: {}", current);
		check(current.camera() > current.player() + 0.05, "with the current camera it should still be on its way down, but " + current);

		setVersion(context, Features.SNEAK_CAMERA, GameVersion.V1_8_9);
		CameraScenarios.Eyes old = CameraScenarios.startSneaking(context, server, base);
		LOGGER.info("Camera height and eye height when sneaking starts, with 1.8.9's camera: {}", old);
		check(Math.abs(old.camera() - old.player()) < TOLERANCE, "with 1.8.9's camera it should be at the eye height at once, but " + old);

		setVersion(context, Features.SNEAK_CAMERA, GameVersion.V1_7_10);
		CameraScenarios.CameraPath down = CameraScenarios.sneakPath(context, server, base, true, 2);
		CameraScenarios.CameraPath up = CameraScenarios.sneakPath(context, server, base, false, 4);
		LOGGER.info("Camera heights at the end of each tick with 1.7.10's camera, starting to sneak: {}, and stopping: {}", down, up);
		check(Math.abs(down.heights().getFirst() - STANDING_EYES) < TOLERANCE, "the camera should start at the standing eyes, but " + down);
		check(Math.abs(down.heights().get(1) - down.eyes()) < TOLERANCE, "1.7.10's camera should be down after a tick, but " + down);
		double left = up.eyes() - up.heights().getFirst();
		check(Math.abs(up.eyes() - STANDING_EYES) < TOLERANCE && left > 0.05, "the camera should start below the eyes, but " + up);
		for (int tick = 1; tick < up.heights().size(); tick++) {
			left *= 0.4;
			check(Math.abs(up.eyes() - up.heights().get(tick) - left) < TOLERANCE, "1.7.10's camera should be " + left
					+ " below the eyes " + tick + " ticks after stopping to sneak, but " + up);
		}
		setVersion(context, Features.SNEAK_CAMERA, GameVersion.CURRENT);
	}

	private static void checkBobPitch(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CameraScenarios.Bobbing current = CameraScenarios.fall(context, server, base);
		LOGGER.info("Falling with the current view bobbing: {}", current);
		check(current.worstFormulaError() < TOLERANCE, "the kept camera pitch should follow 1.8.9's formula, but " + current);
		check(current.pitch() > 1.0, "the kept camera pitch should tilt the view while falling, but " + current);
		check(Math.abs(current.bobbingAngle()) < TOLERANCE, "the current view bobbing should not turn about X without walking, but " + current);

		setVersion(context, Features.BOB_PITCH, GameVersion.V1_8_9);
		CameraScenarios.Bobbing old = CameraScenarios.fall(context, server, base);
		LOGGER.info("Falling with 1.8.9's view bobbing: {}", old);
		check(Math.abs(old.bobbingAngle() - old.pitch()) < TOLERANCE, "1.8.9's view bobbing should turn about X by the camera pitch, but " + old);
		setVersion(context, Features.BOB_PITCH, GameVersion.CURRENT);
	}

	private static void checkHurtTilt(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CameraScenarios.Tilt current = CameraScenarios.hurtFromTheSide(context, server, base);
		LOGGER.info("Hurt direction of the player and of the camera with the current tilt: {}", current);
		check(Math.abs(current.player()) > 1.0F, "the hit should come from the side, but " + current);
		check(current.camera() == current.player(), "with the current tilt the camera should use the player's direction, but " + current);

		setVersion(context, Features.HURT_TILT, GameVersion.V1_8_9);
		CameraScenarios.Tilt old = CameraScenarios.hurtFromTheSide(context, server, base);
		LOGGER.info("Hurt direction of the player and of the camera with 1.8.9's tilt: {}", old);
		check(Math.abs(old.player()) > 1.0F, "the hit should come from the side, but " + old);
		check(old.camera() == 0.0F, "with 1.8.9's tilt the camera should always use direction 0, but " + old);
		setVersion(context, Features.HURT_TILT, GameVersion.CURRENT);
	}

	private static void checkTargetLag(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CameraScenarios.Aim block = CameraScenarios.turnAwayFromBlock(context, server, base);
		CameraScenarios.Aim entity = CameraScenarios.turnAwayFromEntity(context, server, base);
		LOGGER.info("Target right after turning away from a pillar and from an armor stand, and a tick later, with the current "
				+ "direction: {} and {}", block, entity);
		checkAim(block, HitResult.Type.MISS, "a pillar with the current direction");
		checkAim(entity, HitResult.Type.MISS, "an armor stand with the current direction");

		setVersion(context, Features.TARGET_LAG, GameVersion.V1_8_9);
		CameraScenarios.Aim oldBlock = CameraScenarios.turnAwayFromBlock(context, server, base);
		CameraScenarios.Aim oldEntity = CameraScenarios.turnAwayFromEntity(context, server, base);
		LOGGER.info("Target right after turning away from a pillar and from an armor stand, and a tick later, with 1.8.9's "
				+ "direction: {} and {}", oldBlock, oldEntity);
		checkAim(oldBlock, HitResult.Type.BLOCK, "a pillar with 1.8.9's direction");
		checkAim(oldEntity, HitResult.Type.ENTITY, "an armor stand with 1.8.9's direction");
		setVersion(context, Features.TARGET_LAG, GameVersion.CURRENT);
	}

	private static void checkMouseInput(final ClientGameTestContext context) {
		CameraScenarios.EventTurn current = CameraScenarios.turnByEvent(context);
		LOGGER.info("Grabbing the mouse and handling a move event with the current input system: {}", current);
		// Fabric's client game tests cancel vanilla's grab, so that a test run does not take the developer's mouse; the
		// relative mode it would turn on cannot be seen here. 1.8.9's grab is the mod's own and runs.
		check(!current.grab().kept() && !current.grab().hidden(), "the current input system should not use 1.8.9's grab, but "
				+ current);
		double perPixel = current.turned() / CameraScenarios.RELATIVE_PIXELS;
		check(perPixel > 0.0, "the current input system should turn by the event's relative movement, but " + current);

		setVersion(context, Features.MOUSE_INPUT, GameVersion.V1_8_9);
		CameraScenarios.CursorTurn old = CameraScenarios.turnByCursor(context);
		LOGGER.info("Grabbing the mouse and moving the cursor without events with 1.8.9's input system: {}", old);
		check(!old.grab().relative() && old.grab().kept() && old.grab().hidden(), "1.8.9's input system should keep a hidden "
				+ "cursor in the window without relative mode, but " + old);
		double expected = CameraScenarios.MOVED_PIXELS * perPixel;
		check(Math.abs(old.right() - expected) < TURN_TOLERANCE && Math.abs(old.left() + expected) < TURN_TOLERANCE,
				"1.8.9's input system should turn by the cursor's whole movement in the frame after it, " + expected
						+ " degrees each way, but " + old);
		check(old.offRestAfter() == 0.0, "1.8.9's input system should move the cursor back after the turn, but " + old);
		check(old.lateEvent() == 0.0, "1.8.9's input system should not turn again by a late event, but " + old);
		check(old.unfocused() == 0.0 && old.offRestUnfocused() == CameraScenarios.MOVED_PIXELS && old.refocused() == 0.0,
				"1.8.9's input system should leave the cursor alone while the window is not focused, and not turn by where it "
						+ "went, but " + old);
		setVersion(context, Features.MOUSE_INPUT, GameVersion.CURRENT);
	}

	private static void checkRawInput(final ClientGameTestContext context) {
		String current = CameraScenarios.systemScaleHint(context);
		LOGGER.info("SDL's system scale hint with the current raw input: {}", current);
		check(!"1".equals(current), "with the current raw input SDL should not scale the movement, but the hint is " + current);

		setVersion(context, Features.RAW_INPUT, GameVersion.V1_8_9);
		context.waitTicks(2);
		String old = CameraScenarios.systemScaleHint(context);
		LOGGER.info("SDL's system scale hint with 1.8.9's raw input: {}", old);
		check("1".equals(old), "with 1.8.9's raw input SDL should apply the system's scale, but the hint is " + old);

		setVersion(context, Features.RAW_INPUT, GameVersion.CURRENT);
		context.waitTicks(2);
		String back = CameraScenarios.systemScaleHint(context);
		LOGGER.info("SDL's system scale hint after switching raw input back: {}", back);
		check("0".equals(back), "after switching back, SDL should not scale the movement, but the hint is " + back);
	}

	/** Checks what the pick found right after the turn, and that it follows the turn a tick later. */
	private static void checkAim(final CameraScenarios.Aim aim, final HitResult.Type rightAfter, final String situation) {
		check(aim.rightAfter() == rightAfter, "right after turning away from " + situation + " the pick should find " + rightAfter
				+ ", but " + aim);
		check(aim.nextTick() == HitResult.Type.MISS, "a tick after turning away from " + situation + " the pick should miss, but " + aim);
	}
}
