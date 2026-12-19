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
import java.util.Objects;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.KeyMapping;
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
	/** A jump from flat ground lands after 12 ticks; this covers it with room to spare. */
	private static final int JUMP_TICKS = 20;

	private TestSupport() {
	}

	/**
	 * Jumps once from flat ground and returns the highest point the player's feet reached above the ground.
	 */
	static double jumpApex(final ClientGameTestContext context) {
		context.waitFor(client -> client.player != null && client.player.onGround());
		context.waitTicks(5);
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

	static void check(final boolean condition, final String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
