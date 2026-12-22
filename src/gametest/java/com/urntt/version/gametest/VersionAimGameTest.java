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
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Measures what 1.7.10 did differently when aiming and hitting, in a singleplayer world. */
@SuppressWarnings("UnstableApiUsage")
public final class VersionAimGameTest implements FabricClientGameTest {
	/** The speed the client is told the mob moves by. */
	private static final Vec3 PUSH = new Vec3(0.3, 0.4, 0.0);
	private static final int PUSHED_TICKS = 3;
	private static final double GRAVITY = 0.08;
	private static final double DRAG = 0.98F;
	private static final double AIR_FRICTION = 0.91F;
	private static final double GROUND_FRICTION = 0.6F * 0.91F;
	/** What the client takes from an entity's speed each tick before moving it, in every version. */
	private static final double CLIENT_DECAY = 0.98;
	private static final double TOLERANCE = 1.0E-3;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty normal");
			BlockPos base = TestSupport.feet(context);

			checkMissDelay(context, server, base);
			checkTargetBehind(context, server, base.south(4));
			checkMobMotion(context, server, base.south(8));
		}
		TestSupport.resetConfig(context);
	}

	private static void checkMissDelay(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		int current = AimScenarios.ticksToMineAfterMiss(context, server, spot);
		LOGGER.info("Ticks until mining starts after a miss with the current delay: {}", current);
		check(current >= 8 && current < AimScenarios.WATCHED_TICKS, "with the current delay mining should start about 10 ticks "
				+ "after a miss, but it took " + current);

		setVersion(context, Features.MISS_DELAY, GameVersion.V1_7_10);
		// At another block: vanilla would go on mining one that was just left without counting as mining.
		int old = AimScenarios.ticksToMineAfterMiss(context, server, spot.south());
		LOGGER.info("Ticks until mining starts after a miss without a delay, as in 1.7.10: {}", old);
		check(old <= 1, "as in 1.7.10 mining should start at once after a miss, but it took " + old);
		setVersion(context, Features.MISS_DELAY, GameVersion.CURRENT);
	}

	private static void checkTargetBehind(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		// The armor stand's box starts 3.15 blocks away, out of reach, and the stone 3.5 blocks away.
		HitResult.Type current = AimScenarios.pickPastStand(context, server, spot, 3.4);
		LOGGER.info("Aiming at stone past an armor stand out of reach with the current targeting: {}", current);
		check(current == HitResult.Type.MISS, "an armor stand out of reach should hide the stone now, but found " + current);

		setVersion(context, Features.TARGET_BEHIND, GameVersion.V1_7_10);
		HitResult.Type old = AimScenarios.pickPastStand(context, server, spot, 3.4);
		LOGGER.info("Aiming at stone past an armor stand out of reach with 1.7.10's targeting: {}", old);
		check(old == HitResult.Type.BLOCK, "with 1.7.10's targeting the view should find the stone, but found " + old);
		// This one starts 2.95 blocks away.
		HitResult.Type near = AimScenarios.pickPastStand(context, server, spot, 3.2);
		LOGGER.info("Aiming at stone past an armor stand within reach with 1.7.10's targeting: {}", near);
		check(near == HitResult.Type.ENTITY, "with 1.7.10's targeting the view should find an armor stand within reach, but found "
				+ near);
		setVersion(context, Features.TARGET_BEHIND, GameVersion.CURRENT);
	}

	private static void checkMobMotion(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		AimScenarios.MobMotion current = AimScenarios.moveMob(context, server, spot, PUSH, PUSHED_TICKS);
		LOGGER.info("A pushed husk on the client with the current rules: {}", current);
		check(current.moved().stream().allMatch(moved -> moved.length() < TOLERANCE), "a husk should only follow the server now, "
				+ "but moved by " + current.moved());
		check(current.offAfterUpdate() < TOLERANCE, "the client should follow the server's husk, but was off by "
				+ current.offAfterUpdate());

		setVersion(context, Features.MOB_MOTION, GameVersion.V1_7_10);
		AimScenarios.MobMotion old = AimScenarios.moveMob(context, server, spot, PUSH, PUSHED_TICKS);
		LOGGER.info("A pushed husk on the client with 1.7.10's rules: {}", old);
		Vec3 speed = PUSH;
		Vec3 expected = Vec3.ZERO;
		for (int tick = 0; tick < PUSHED_TICKS; tick++) {
			speed = speed.scale(CLIENT_DECAY);
			expected = expected.add(speed);
			double friction = tick == 0 ? GROUND_FRICTION : AIR_FRICTION;
			speed = new Vec3(speed.x * friction, (speed.y - GRAVITY) * DRAG, 0.0);
			check(old.moved().get(tick).distanceTo(expected) < TOLERANCE, "after " + (tick + 1) + " ticks 1.7.10's husk should have "
					+ "moved by " + expected + ", but moved by " + old.moved().get(tick));
		}
		// On the ground, gravity goes on pressing it down within the tick, but the ground holds it.
		check(old.offAfterUpdate() < TOLERANCE, "the client should still follow the server's husk with 1.7.10's rules, but was "
				+ "off by " + old.offAfterUpdate());
		check(old.targetShift().length() < TOLERANCE, "1.7.10's husk should go on to the position the server told, but its own "
				+ "movement shifted that by " + old.targetShift());
		setVersion(context, Features.MOB_MOTION, GameVersion.CURRENT);
	}
}
