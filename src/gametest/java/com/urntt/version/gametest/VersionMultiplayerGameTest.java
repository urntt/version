package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.APEX_1_8_9;
import static com.urntt.version.gametest.TestSupport.APEX_CURRENT;
import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkApex;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.configure;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.client.Scene;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.SuggestionsPayload;
import com.urntt.version.server.ServerRules;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Properties;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Checks a local dedicated server, which the client reaches as {@code localhost}: the server's versions reach the
 * client as suggestions, which the client follows or declines per feature, and a server that does not show that it
 * has the mod is limited by the multiplayer mode.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionMultiplayerGameTest implements FabricClientGameTest {
	/** Room for three columns of 15 in 1.7.10's player list. */
	private static final int MAX_PLAYERS = 45;
	/** Ticks after which a server that has not suggested anything will not do so by itself. */
	private static final int SILENCE_TICKS = 20;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		CapturedCommands.listen();

		Properties properties = new Properties();
		properties.setProperty("max-players", String.valueOf(MAX_PLAYERS));
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(properties)) {
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				server.runCommand("gamemode survival @a");
				checkSuggestions(context, server);
				checkServerRule(context, server);
				checkServerShape(context, server);
				checkServerCombat(context, server);
				checkPlayerList(context);
			}
			checkLateChannel(context, server);

			SilentServer.enabled = true;
			try (TestDedicatedServerConnection connection = server.connect()) {
				connection.waitForChunksRender();
				server.runCommand("gamemode survival @a");
				checkServerWithoutMod(context);
			} finally {
				SilentServer.enabled = false;
			}
		}

		TestSupport.resetConfig(context);
	}

	private static void checkSuggestions(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		Scene scene = context.computeOnClient(client -> VersionClient.controller().scene());
		check(scene instanceof Scene.Multiplayer, "a dedicated server should count as multiplayer, got " + scene);
		context.waitFor(client -> VersionClient.controller().suggestions().isPresent());
		checkApex(context, APEX_CURRENT, "on a server with the mod that applies the current release");

		server.runCommand("version preset 1.8.9");
		waitForSuggestion(context, GameVersion.V1_8_9);
		checkApex(context, APEX_1_8_9, "following a server that applies 1.8.9, with the client's own choice current");
		try {
			String file = Files.readString(ServerRules.defaultPath());
			check(file.contains("\"" + Features.VELOCITY_CUTOFF.id() + "\": \"1.8.9\""), "the server should save its versions: " + file);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}

		configure(context, config -> config.setFollowServer(Features.VELOCITY_CUTOFF, false));
		checkApex(context, APEX_CURRENT, "after declining the server's suggestion");
		configure(context, config -> config.setFollowServer(Features.VELOCITY_CUTOFF, true));

		server.runCommand("version set velocity_cutoff current");
		waitForSuggestion(context, GameVersion.CURRENT);
		configure(context, config -> config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V1_8_9));
		checkApex(context, APEX_CURRENT, "following a server that applies the current release, with the client's own choice 1.8.9");
		configure(context, config -> config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.CURRENT));

		boolean playerMayRun = server.computeOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
			return CapturedCommands.latest().getRoot().getChild("version").canUse(player.createCommandSourceStack());
		});
		check(!playerMayRun, "on a dedicated server, /version and its subcommands should keep vanilla's gamemaster requirement");
	}

	/**
	 * A server rule: the server's own player gets the server's box, and the client's follows the suggestion unless the
	 * player declines it.
	 */
	private static void checkServerRule(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		server.runCommand("version set sneak_box 1.8.9");
		waitForSuggestion(context, Features.SNEAK_BOX, GameVersion.V1_8_9);
		PoseScenarios.Shape followed = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking on a server that applies 1.8.9's box, following it: {}", followed);
		checkClose(followed.client().height(), VersionMovementGameTest.STANDING_HEIGHT, "the client's box while following the server");
		checkClose(followed.server().height(), VersionMovementGameTest.STANDING_HEIGHT, "the server's box with its 1.8.9 box");

		configure(context, config -> config.setFollowServer(Features.SNEAK_BOX, false));
		PoseScenarios.Shape declined = PoseScenarios.sneaking(context, server);
		LOGGER.info("Sneaking on a server that applies 1.8.9's box, declining it: {}", declined);
		checkClose(declined.client().height(), VersionMovementGameTest.CROUCHING_HEIGHT, "the client's box after declining the server's");
		checkClose(declined.server().height(), VersionMovementGameTest.STANDING_HEIGHT, "the server's box, which ignores the client's choice");
		configure(context, config -> config.setFollowServer(Features.SNEAK_BOX, true));

		server.runCommand("version set sneak_box current");
		waitForSuggestion(context, Features.SNEAK_BOX, GameVersion.CURRENT);
	}

	/**
	 * A block shape, a server rule both sides apply: while following the server, the client collides with the server's
	 * ladder; after declining it, with its own, while the server keeps its.
	 */
	private static void checkServerShape(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		BlockPos ladder = BlockScenarios.spot(server, TestSupport.feet(context), 0);
		fill(server, ladder.east(), ladder.east(), "minecraft:stone");
		server.runCommand("version set ladder_shape 1.8.9");
		waitForSuggestion(context, Features.LADDER_SHAPE, GameVersion.V1_8_9);
		VoxelShape current = Block.box(13.0, 0.0, 0.0, 16.0, 16.0, 16.0);
		VoxelShape old = Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0);
		BlockScenarios.Shapes followed = BlockScenarios.place(context, server, ladder, "minecraft:ladder[facing=west]");
		LOGGER.info("A ladder on a server that applies 1.8.9's shape, following it: {}", followed);
		check(VersionBlocksGameTest.same(followed.clientCollision(), old), "the client should follow the server's ladder");
		check(VersionBlocksGameTest.same(followed.serverCollision(), old), "the server should apply its 1.8.9 ladder");

		configure(context, config -> config.setFollowServer(Features.LADDER_SHAPE, false));
		BlockScenarios.Shapes declined = BlockScenarios.read(context, server, ladder);
		LOGGER.info("A ladder on a server that applies 1.8.9's shape, declining it: {}", declined);
		check(VersionBlocksGameTest.same(declined.clientCollision(), current), "after declining, the client should use its own "
				+ "ladder, the current one");
		check(VersionBlocksGameTest.same(declined.serverCollision(), old), "the server should keep its ladder, whatever the "
				+ "client chose");
		configure(context, config -> config.setFollowServer(Features.LADDER_SHAPE, true));

		server.runCommand("version set ladder_shape current");
		waitForSuggestion(context, Features.LADDER_SHAPE, GameVersion.CURRENT);
	}

	/**
	 * A server rule computed only by the server: the damage of a quick hit follows the server's attack cooldown, also
	 * when the player declines the suggestion.
	 */
	private static void checkServerCombat(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		// Only the attack cooldown differs from the current release, so the weapon and its modifiers keep current values.
		server.runCommand("version preset current");
		waitForSuggestion(context, Features.WEAPONS, GameVersion.CURRENT);
		CombatScenarios.setUp(context, server, TestSupport.feet(context));
		try {
			server.runCommand("version set attack_cooldown 1.8.9");
			waitForSuggestion(context, Features.ATTACK_COOLDOWN, GameVersion.V1_8_9);
			configure(context, config -> config.setFollowServer(Features.ATTACK_COOLDOWN, false));
			CombatScenarios.Hit declined = CombatScenarios.quickHit(context, server);
			LOGGER.info("A quick hit on a server without an attack cooldown, declining it: {}", declined);
			check(declined.damage() == 6.0F, "the server should deal full damage with its 1.8.9 cooldown, but " + declined);
			configure(context, config -> config.setFollowServer(Features.ATTACK_COOLDOWN, true));

			server.runCommand("version set attack_cooldown current");
			waitForSuggestion(context, Features.ATTACK_COOLDOWN, GameVersion.CURRENT);
			CombatScenarios.Hit current = CombatScenarios.quickHit(context, server);
			LOGGER.info("A quick hit on a server with the current attack cooldown: {}", current);
			check(current.damage() < 2.0F, "the server should weaken a quick hit with its current cooldown, but " + current);
		} finally {
			CombatScenarios.remove(server, CombatScenarios.TARGET);
		}
	}

	/** 1.7.10's player list has a slot for each player the server has room for, in columns of at most 20. */
	private static void checkPlayerList(final ClientGameTestContext context) {
		setVersion(context, Features.TAB_LIST, GameVersion.V1_7_10);
		OverlayScenarios.showPlayerList(context);
		setVersion(context, Features.TAB_LIST, GameVersion.CURRENT);
		int left = (OverlayScenarios.guiWidth(context) - 300) / 2;
		List<FillRecorder.Fill> background = FillRecorder.at(left - 1, 9);
		List<List<FillRecorder.Fill>> columns = List.of(FillRecorder.from(left), FillRecorder.from(left + 100),
				FillRecorder.from(left + 200));
		LOGGER.info("1.7.10's player list on a server for {}: background {}, slots per column {}", MAX_PLAYERS, background,
				columns.stream().map(List::size).toList());
		check(background.equals(List.of(new FillRecorder.Fill(left - 1, 9, left + 300, 10 + 15 * 9, 0x80000000))),
				"the list should be 300 wide with 15 rows, but its background is " + background);
		check(columns.stream().allMatch(column -> column.size() == 15
				&& column.getFirst().x1() == column.getFirst().x0() + 99), "the list should have 3 columns of 15 slots, 99 wide, "
				+ "but " + columns);
	}

	/**
	 * A client of an older release that joins through ViaVersion only registers its channels once it is in the world. This
	 * client does the same when it gets its receiver there.
	 */
	private static void checkLateChannel(final ClientGameTestContext context, final TestDedicatedServerContext server) {
		server.runCommand("version set velocity_cutoff 1.8.9");
		ClientPlayNetworking.PlayPayloadHandler<SuggestionsPayload> handler = context.computeOnClient(client -> takeReceiver());
		check(handler != null, "the client should have had a receiver for suggestions");
		try (TestDedicatedServerConnection connection = server.connect()) {
			connection.waitForChunksRender();
			context.waitTicks(SILENCE_TICKS);
			check(context.computeOnClient(client -> VersionClient.controller().suggestions().isEmpty()),
					"a client that has not registered the channel should receive no suggestions");
			context.runOnClient(client -> ClientPlayNetworking.registerGlobalReceiver(SuggestionsPayload.TYPE, handler));
			waitForSuggestion(context, GameVersion.V1_8_9);
			LOGGER.info("A client that registers the channel in the world receives the server's suggestions");
			checkApex(context, APEX_1_8_9, "following the suggestions received after joining");
			server.runCommand("version set velocity_cutoff current");
			waitForSuggestion(context, GameVersion.CURRENT);
		} finally {
			// It is only missing if a check has failed.
			context.runOnClient(client -> ClientPlayNetworking.registerGlobalReceiver(SuggestionsPayload.TYPE, handler));
		}
	}

	@SuppressWarnings("unchecked")
	private static ClientPlayNetworking.PlayPayloadHandler<SuggestionsPayload> takeReceiver() {
		return (ClientPlayNetworking.PlayPayloadHandler<SuggestionsPayload>) ClientPlayNetworking.unregisterGlobalReceiver(
				SuggestionsPayload.TYPE.id());
	}

	private static void checkServerWithoutMod(final ClientGameTestContext context) {
		context.waitTicks(SILENCE_TICKS);
		check(context.computeOnClient(client -> VersionClient.controller().suggestions().isEmpty()),
				"a silent server should not count as a server with the mod");
		configure(context, config -> config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V1_8_9));
		check(context.computeOnClient(client -> VersionClient.controller().isLimited()), "a ruled-out server limits the features");
		checkApex(context, APEX_CURRENT, "on a server without the mod that the multiplayer mode rules out");

		configure(context, config -> {
			config.setServers(List.of("localhost"));
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		});
		checkApex(context, APEX_1_8_9, "on a whitelisted server without the mod");

		configure(context, config -> config.setMultiplayerMode(MultiplayerMode.BLACKLIST));
		checkApex(context, APEX_CURRENT, "on a blacklisted server without the mod");
	}

	private static void waitForSuggestion(final ClientGameTestContext context, final GameVersion version) {
		waitForSuggestion(context, Features.VELOCITY_CUTOFF, version);
	}

	private static void waitForSuggestion(final ClientGameTestContext context, final Feature feature, final GameVersion version) {
		context.waitFor(client -> VersionClient.controller().suggestions()
				.map(suggestions -> suggestions.get(feature) == version)
				.orElse(false));
	}
}
