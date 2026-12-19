package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the movement features in a singleplayer world, each in both of its versions. The integrated server follows
 * the host, so its own check of the player's movement applies the same rules.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionMovementGameTest implements FabricClientGameTest {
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
}
