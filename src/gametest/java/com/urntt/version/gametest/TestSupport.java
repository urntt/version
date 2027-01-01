package com.urntt.version.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.KeyMapping;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared helpers for the client game tests.
 */
@SuppressWarnings("UnstableApiUsage")
final class TestSupport {
	static final Logger LOGGER = LoggerFactory.getLogger("version-gametest");

	/** The highest jump from flat ground with 1.8.9's velocity cutoff, in blocks. */
	static final double APEX_1_8_9 = 1.24919;
	/** The highest jump from flat ground with the current release's velocity cutoff, in blocks. */
	static final double APEX_CURRENT = 1.25220;
	/** The two apexes differ by 0.003 blocks; a measurement must be much closer than that to one of them. */
	private static final double APEX_TOLERANCE = 1.0E-4;
	/** Positions computed from exact collisions agree far more closely than this. */
	private static final double POSITION_TOLERANCE = 1.0E-6;
	/** A jump from flat ground lands after 12 ticks; this covers it with room to spare. */
	private static final int JUMP_TICKS = 20;

	private TestSupport() {
	}

	/**
	 * Waits until nothing loads the resources again, as other mods, such as OneConfig, do, and the older textures, which
	 * begin a tick after they were chosen. Keys do nothing until that is done.
	 */
	static void waitForResources(final ClientGameTestContext context) {
		do {
			context.waitFor(client -> client.gui.overlay() == null);
			context.waitTicks(5);
		} while (context.computeOnClient(client -> client.gui.overlay() != null));
	}

	/**
	 * Jumps once from flat ground and returns the highest point the player's feet reached above the ground.
	 */
	static double jumpApex(final ClientGameTestContext context) {
		waitForResources(context);
		context.waitFor(client -> client.player != null && client.player.onGround());
		double ground = context.computeOnClient(client -> client.player.getY());
		double highest = ground;
		context.getInput().holdKey(options -> options.keyJump);
		for (int tick = 0; tick < JUMP_TICKS; tick++) {
			context.waitTick();
			if (tick == 2) {
				context.getInput().releaseKey(options -> options.keyJump);
			}
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()));
		}
		context.waitFor(client -> client.player.onGround());
		return highest - ground;
	}

	/** Jumps and checks that the highest point matches {@code expected}. */
	static void checkApex(final ClientGameTestContext context, final double expected, final String situation) {
		double apex = jumpApex(context);
		LOGGER.info("Highest jump {}: {}", situation, apex);
		check(Math.abs(apex - expected) < APEX_TOLERANCE,
				"expected the highest jump " + situation + " to be " + expected + " blocks, got " + apex);
	}

	/** Sets the client's own version of {@code feature}. */
	static void setVersion(final ClientGameTestContext context, final Feature feature, final GameVersion version) {
		configure(context, config -> config.setVersion(feature, version));
	}

	/**
	 * Teleports the player to the exact position, facing {@code yaw}, and waits until the client has it and the player
	 * has settled.
	 */
	static void teleport(final ClientGameTestContext context, final TestServerContext server, final Vec3 position,
			final float yaw) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %.5f %.5f %.5f %.1f 0", position.x, position.y, position.z, yaw));
		context.waitFor(client -> client.player != null && client.player.position().distanceTo(position) < 1.0E-4);
		context.waitTicks(5);
	}

	/**
	 * Gives the local player {@code velocity} right before a tick and returns how far the player moved in that tick.
	 */
	static Vec3 moveOneTick(final ClientGameTestContext context, final Vec3 velocity) {
		Vec3 before = context.computeOnClient(client -> {
			client.player.setDeltaMovement(velocity);
			return client.player.position();
		});
		context.waitTick();
		return context.computeOnClient(client -> client.player.position()).subtract(before);
	}

	/** The block the player's feet are in, where the test world's ground ends. */
	static BlockPos feet(final ClientGameTestContext context) {
		context.waitFor(client -> client.player != null && client.player.onGround());
		return context.computeOnClient(client -> client.player.blockPosition());
	}

	/** Fills a box of blocks with {@code block}, an id such as {@code minecraft:stone}. */
	static void fill(final TestServerContext server, final BlockPos from, final BlockPos to, final String block) {
		server.runCommand(String.format(Locale.ROOT, "fill %d %d %d %d %d %d %s",
				from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ(), block));
	}

	static void checkClose(final double actual, final double expected, final String what) {
		check(Math.abs(actual - expected) < POSITION_TOLERANCE, "expected " + what + " to be " + expected + ", got " + actual);
	}

	/** The version the client applies for {@code feature} right now. */
	static GameVersion clientVersion(final ClientGameTestContext context, final Feature feature) {
		return context.computeOnClient(client -> VersionClient.controller().version(feature));
	}

	/**
	 * Changes the mod's configuration on the client thread.
	 */
	static void configure(final ClientGameTestContext context, final Consumer<VersionConfig> change) {
		context.runOnClient(client -> change.accept(VersionClient.config()));
	}

	/** Restores the defaults the tests start from, in custom mode. */
	static void resetConfig(final ClientGameTestContext context) {
		configure(context, config -> {
			config.setMode(ConfigMode.CUSTOM);
			config.setEnabled(true);
			config.setSwingOnClicks(false);
			for (Feature feature : Features.ALL) {
				config.setVersion(feature, GameVersion.CURRENT);
				config.setFollowServer(feature, true);
			}
			config.setSingleplayerDefault(SceneRules.DEFAULTS.singleplayerDefault());
			config.setMultiplayerDefault(SceneRules.DEFAULTS.multiplayerDefault());
			config.setResetOnWorldExit(SceneRules.DEFAULTS.resetOnWorldExit());
			config.setResetOnGameExit(SceneRules.DEFAULTS.resetOnGameExit());
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
			config.setServers(SceneRules.DEFAULTS.servers());
			// No question about the textures of 1.8.9 over the title screen or the pause menu.
			VersionClient.textures().files().allow(false);
		});
	}

	/**
	 * Returns the mod's key mapping registered under {@code name}, bound to {@code key} for the test.
	 */
	static KeyMapping bindKey(final ClientGameTestContext context, final String name, final String key) {
		KeyMapping mapping = Objects.requireNonNull(KeyMapping.get(name), name);
		context.runOnClient(client -> {
			mapping.setKey(InputConstants.getKey(key));
			KeyMapping.resetMapping();
		});
		return mapping;
	}

	static void unbindKey(final ClientGameTestContext context, final KeyMapping mapping) {
		context.runOnClient(client -> {
			mapping.setKey(mapping.getDefaultKey());
			KeyMapping.resetMapping();
		});
	}

	/** Waits until the server has done {@code ticks} ticks. The client does more of them where the server cannot keep up. */
	static void waitForServer(final ClientGameTestContext context, final TestServerContext server, final int ticks) {
		int end = server.computeOnServer(MinecraftServer::getTickCount) + ticks;
		int rounds = 0;
		while (server.computeOnServer(MinecraftServer::getTickCount) < end) {
			check(rounds++ < 100 * ticks, "the server should do " + ticks + " ticks");
			context.waitTick();
		}
	}

	/** Measures {@code what} with the current release's version of {@code feature} and with 1.8.9's, and leaves the former. */
	static void compare(final ClientGameTestContext context, final Feature feature, final String what, final Supplier<String> measure,
			final String older, final String current) {
		setVersion(context, feature, GameVersion.CURRENT);
		String now = measure.get();
		setVersion(context, feature, GameVersion.V1_8_9);
		String then = measure.get();
		setVersion(context, feature, GameVersion.CURRENT);
		LOGGER.info("{}: {} now, {} in 1.8.9", what, now, then);
		check(now.equals(current), what + " should be: " + current + ", was: " + now);
		check(then.equals(older), "in 1.8.9, " + what + " should be: " + older + ", was: " + then);
	}

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
