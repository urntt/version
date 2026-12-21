package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * Measures the block entity features in a singleplayer world, each in both of its versions, through what their
 * renderers draw: where and how large a spawner draws its mob, and the widths, height, and turn of a beacon's beam.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionBlockEntityGameTest implements FabricClientGameTest {
	private static final float TOLERANCE = 1.0E-4F;
	/** How close a far beam's width must be: the player's distance from it is a little off the block. */
	private static final float WIDTH_TOLERANCE = 0.01F;
	/** How close a beam's turn must be to the expected one, in degrees. */
	private static final float TURN_TOLERANCE = 0.05F;
	/** The zombie's largest size, its height. */
	private static final float ZOMBIE_HEIGHT = 1.95F;
	private static final int NEAR = 6;
	/** Far enough that the current beam widens, which it does beyond 96 blocks. */
	private static final int FAR = 120;
	/** Chunks to render while the beacon is watched from afar. */
	private static final int BEACON_RENDER_DISTANCE = 10;
	private static final int SKY_HEIGHT = 2048;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode creative @a");
			BlockPos base = TestSupport.feet(context);

			checkSpawnerMob(context, server, base);
			checkBeaconBeam(context, server, base);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkSpawnerMob(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spawner = BlockEntityScenarios.spawner(context, server, base);
		List<BlockEntityPoses.Mob> current = BlockEntityScenarios.mobs(context);
		setVersion(context, Features.SPAWNER_MOB, GameVersion.V1_8_9);
		List<BlockEntityPoses.Mob> old = BlockEntityScenarios.mobs(context);
		setVersion(context, Features.SPAWNER_MOB, GameVersion.CURRENT);
		BlockEntityScenarios.remove(server, spawner);
		LOGGER.info("A spawner's zombie, from the spawner's corner and its scale, current and 1.8.9: {} and {}",
				current.isEmpty() ? "none" : current.getLast(), old.isEmpty() ? "none" : old.getLast());
		check(!current.isEmpty() && !old.isEmpty(), "the spawner should draw its zombie");
		for (BlockEntityPoses.Mob mob : current) {
			check(Math.abs(mob.origin().y() - 0.2F) < TOLERANCE && horizontalFromCenter(mob) < TOLERANCE
					&& Math.abs(mob.scale() - 0.53125F / ZOMBIE_HEIGHT) < TOLERANCE, "the current spawner should draw its "
					+ "zombie from 0.2 above the middle of its bottom, at 0.53125 / 1.95, but " + mob);
		}
		// Tilted by 30 degrees around a point 0.4 up, then moved 0.4 down along the tilted axis.
		float height = 0.4F - 0.4F * Mth.cos(30.0F * Mth.DEG_TO_RAD);
		float sideways = 0.4F * Mth.sin(30.0F * Mth.DEG_TO_RAD);
		for (BlockEntityPoses.Mob mob : old) {
			check(Math.abs(mob.origin().y() - height) < TOLERANCE && Math.abs(horizontalFromCenter(mob) - sideways) < TOLERANCE
					&& Math.abs(mob.scale() - 0.4375F) < TOLERANCE, "1.8.9's spawner should draw its zombie from " + height
					+ " up and " + sideways + " to the side of the middle, at 0.4375, but " + mob);
		}
	}

	private static float horizontalFromCenter(final BlockEntityPoses.Mob mob) {
		return (float) Math.hypot(mob.origin().x() - 0.5F, mob.origin().z() - 0.5F);
	}

	private static void checkBeaconBeam(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		// The tests render 5 chunks, too few to see the beacon from where the current beam widens.
		int renderDistance = BlockEntityScenarios.setRenderDistance(context, BEACON_RENDER_DISTANCE);
		try {
			measureBeaconBeam(context, server, BlockEntityScenarios.beacon(context, server, base, NEAR));
		} finally {
			BlockEntityScenarios.setRenderDistance(context, renderDistance);
		}
	}

	private static void measureBeaconBeam(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos beacon) {
		int top = context.computeOnClient(client -> client.level.getMaxY() + 1);
		List<BlockEntityPoses.Beam> currentNear = BlockEntityScenarios.beams(context);
		BlockEntityScenarios.watchBeaconFrom(context, server, beacon, FAR);
		List<BlockEntityPoses.Beam> currentFar = BlockEntityScenarios.beams(context);
		setVersion(context, Features.BEACON_BEAM, GameVersion.V1_8_9);
		List<BlockEntityPoses.Beam> oldFar = BlockEntityScenarios.beams(context);
		BlockEntityScenarios.watchBeaconFrom(context, server, beacon, NEAR);
		List<BlockEntityPoses.Beam> oldNear = BlockEntityScenarios.beams(context);
		setVersion(context, Features.BEACON_BEAM, GameVersion.CURRENT);
		BlockEntityScenarios.remove(server, beacon);
		LOGGER.info("A beacon's beam near and {} blocks away, current: {} and {}; 1.8.9: {} and {}", FAR, last(currentNear),
				last(currentFar), last(oldNear), last(oldFar));
		check(!currentNear.isEmpty() && !currentFar.isEmpty() && !oldNear.isEmpty() && !oldFar.isEmpty(),
				"the beacon should draw its beam near and far");
		for (BlockEntityPoses.Beam beam : currentNear) {
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.25F) < TOLERANCE
					&& beam.height() == SKY_HEIGHT
					&& turnOff(beam.turn(), beam.animationTime() * 2.25F - 45.0F) < TURN_TOLERANCE, "the current beam near the "
					+ "beacon should have a glow 0.25 wide, reach 2048 up, and turn by 2.25 degrees a tick, but " + beam);
		}
		for (BlockEntityPoses.Beam beam : currentFar) {
			float widened = FAR / 96.0F;
			check(Math.abs(beam.solidRadius() - 0.2F * widened) < WIDTH_TOLERANCE
					&& Math.abs(beam.glowRadius() - 0.25F * widened) < WIDTH_TOLERANCE,
					"the current beam " + FAR + " blocks away should be " + widened + " times as wide, but " + beam);
		}
		for (BlockEntityPoses.Beam beam : oldNear) {
			double time = beam.gameTime() + Mth.frac(beam.animationTime());
			float expected = (float) Math.toDegrees((time * 0.0375) % (Math.PI / 2.0)) - 45.0F;
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.3F) < TOLERANCE
					&& beam.height() == top - (beacon.getY() + beam.beamStart()) && turnOff(beam.turn(), expected) < TURN_TOLERANCE,
					"1.8.9's beam should have a glow 0.3 wide, reach the top of the world at " + top + ", and turn by 0.0375 "
							+ "radians a tick, but " + beam + ", expected a turn of " + expected);
		}
		for (BlockEntityPoses.Beam beam : oldFar) {
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.3F) < TOLERANCE,
					"1.8.9's beam far away should keep its width, but " + beam);
		}
	}

	private static Object last(final List<BlockEntityPoses.Beam> beams) {
		return beams.isEmpty() ? "none" : beams.getLast();
	}

	/** How far apart two turns of a square beam are, in degrees: a quarter turn looks the same. */
	private static float turnOff(final float turn, final float expected) {
		float difference = Math.floorMod(Math.round((turn - expected) * 1000.0F), 90_000) / 1000.0F;
		return Math.min(difference, 90.0F - difference);
	}
}
