package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.teleport;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.ClientLevelDataAccessor;
import com.urntt.version.gametest.mixin.ParticleEngineAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SuspendedTownParticle;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/**
 * 1.7.10's fog and particles at the bottom of the world. The test world is superflat, which the client takes for another one
 * here. What is checked is the fog of the last frame, and all particles of many ticks.
 */
public final class VersionVoidGameTest implements FabricClientGameTest {
	/** The feet of a player in a dark room, 5 blocks above the bottom of the world, and in one 20 blocks above it. */
	private static final BlockPos LOW = new BlockPos(8, -59, 8);
	private static final BlockPos HIGH = new BlockPos(24, -44, 8);
	/** On the ground, with nothing but air above it. */
	private static final BlockPos OPEN = new BlockPos(48, -60, 8);
	private static final String OUTSIDE = "air 0.0 to 1024.0, sky 128.0, clouds 2048.0";
	private static final int TICKS = 300;
	/** How many particles there should be in a tick, by the chance of each height. */
	private static final double EXPECTED = 44.92;
	private static final double PRECISION = 0.05;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("time set noon");
			context.runOnClient(client -> client.options.renderDistance().set(8));
			for (BlockPos room : new BlockPos[] {LOW, HIGH}) {
				fill(server, room.offset(-2, -1, -2), room.offset(2, 3, 2), "stone");
				fill(server, room.offset(-1, 0, -1), room.offset(1, 2, 1), "air");
			}
			setFlat(context, false);
			fog(context, server);
			particles(context, server);
		}
		context.restoreDefaultGameOptions();
		TestSupport.resetConfig(context);
	}

	private static void setFlat(final ClientGameTestContext context, final boolean isFlat) {
		context.runOnClient(client -> ((ClientLevelDataAccessor) client.level.getLevelData()).versionTest$setFlat(isFlat));
	}

	private static void go(final ClientGameTestContext context, final TestServerContext server, final BlockPos place) {
		teleport(context, server, Vec3.atBottomCenterOf(place), 0.0F);
		waitForServer(context, server, 5);
	}

	private static String describe(final ClientGameTestContext context) {
		context.waitTicks(2);
		FogData fog = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData);
		return String.format("air %.1f to %.1f, sky %.1f, clouds %s", Math.abs(fog.environmentalStart), fog.environmentalEnd, fog.skyEnd,
				fog.cloudEnd == -2.0F ? "colored" : String.format("%.1f", fog.cloudEnd));
	}

	private static void expect(final ClientGameTestContext context, final String where, final String oldest, final String current) {
		compare(context, Features.VOID_FOG, "the fog " + where, () -> describe(context), current, current);
		setVersion(context, Features.VOID_FOG, GameVersion.V1_7_10);
		String then = describe(context);
		setVersion(context, Features.VOID_FOG, GameVersion.CURRENT);
		LOGGER.info("The fog {} in 1.7.10: {}", where, then);
		check(then.equals(oldest), "in 1.7.10, the fog " + where + " should be: " + oldest + ", was: " + then);
	}

	private static void fog(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("gamemode survival @a");
		go(context, server, LOW);
		// (5 + 1.62 + 4) / 32, squared, of 100 blocks.
		String near = "air 8.3 to 11.0, sky 11.0, clouds colored";
		expect(context, "near bedrock", near, OUTSIDE);
		setVersion(context, Features.DISTANCE_FOG, GameVersion.V1_8_9);
		expect(context, "near bedrock with 1.8.9's distance", near, "air 96.0 to 128.0, sky 128.0, clouds colored");
		setVersion(context, Features.DISTANCE_FOG, GameVersion.CURRENT);
		server.runCommand("gamemode creative @a");
		waitForServer(context, server, 3);
		expect(context, "near bedrock in creative mode", OUTSIDE, OUTSIDE);
		server.runCommand("gamemode survival @a");
		setFlat(context, true);
		expect(context, "near bedrock in a superflat world", OUTSIDE, OUTSIDE);
		setFlat(context, false);
		server.runCommand("effect give @a blindness 1000 0 true");
		waitForServer(context, server, 3);
		String blind = describe(context);
		expect(context, "near bedrock with blindness", blind, blind);
		server.runCommand("effect clear @a");
		waitForServer(context, server, 3);
		// The light of the sky, but none of the sun's: 15/16 and the height are more than enough.
		fill(server, LOW.offset(-1, 3, -1), LOW.offset(1, 3, 1), "glass");
		fill(server, LOW.offset(-1, 4, -1), LOW.offset(1, 30, 1), "glass");
		waitForServer(context, server, 10);
		expect(context, "near bedrock in full light", OUTSIDE, OUTSIDE);
		fill(server, LOW.offset(-1, 3, -1), LOW.offset(1, 3, 1), "stone");
		go(context, server, HIGH);
		expect(context, "a little higher", "air 48.1 to 64.1, sky 64.1, clouds colored", OUTSIDE);
	}

	private static void particles(final ClientGameTestContext context, final TestServerContext server) {
		go(context, server, OPEN);
		expectParticles(context, "in 1.8.9", GameVersion.V1_8_9, 0.0);
		expectParticles(context, "near bedrock", GameVersion.V1_7_10, EXPECTED);
		setFlat(context, true);
		expectParticles(context, "in a superflat world", GameVersion.V1_7_10, 0.0);
		setFlat(context, false);
		go(context, server, HIGH.above(4));
		expectParticles(context, "further up", GameVersion.V1_7_10, 0.0);
	}

	/** @param expected how many there should be above the bottom of the world. The air below it has many more. */
	private static void expectParticles(final ClientGameTestContext context, final String where, final GameVersion version, final double expected) {
		setVersion(context, Features.VOID_PARTICLES, version);
		double count = context.computeOnClient(client -> {
			var added = ((ParticleEngineAccessor) client.particleEngine).versionTest$getNew();
			added.clear();
			for (int i = 0; i < TICKS; i++) {
				client.level.animateTick(client.player.getBlockX(), client.player.getBlockY(), client.player.getBlockZ());
			}
			List<Double> heights = added.stream().filter(SuspendedTownParticle.class::isInstance).map(Particle::getBoundingBox)
					.map(box -> box.getCenter().y - client.level.getMinY()).toList();
			added.clear();
			check(heights.stream().allMatch(height -> height < 7.1), "the void's particles should be in the lowest 7 blocks");
			return (double) heights.stream().filter(height -> height >= 0.0).count() / TICKS;
		});
		setVersion(context, Features.VOID_PARTICLES, GameVersion.CURRENT);
		LOGGER.info("The void's particles {}: {} in a tick", where, count);
		check(Math.abs(count - expected) <= expected * PRECISION, "there should be about " + expected + " of the void's particles in a tick " + where + ", but are "
				+ count);
	}
}
