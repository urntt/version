package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.APEX_1_8_9;
import static com.urntt.version.gametest.TestSupport.APEX_CURRENT;
import static com.urntt.version.gametest.TestSupport.bindKey;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkApex;
import static com.urntt.version.gametest.TestSupport.configure;
import static com.urntt.version.gametest.TestSupport.waitForResources;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.tree.CommandNode;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.commands.CommandSourceStack;

/**
 * Checks the first feature in a singleplayer world, the main toggle and its key, disabled mode, OneConfig mode where
 * OneConfig is installed, the integrated server following its host, and the {@code /version} subcommands merged into
 * vanilla's command.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionClientGameTest implements FabricClientGameTest {
	/** Ticks OneConfig gets to write a change to its file. */
	private static final int ONECONFIG_SAVE_TICKS = 100;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		CapturedCommands.listen();
		KeyMapping toggleKey = bindKey(context, VersionClient.TOGGLE_KEY_NAME, "key.keyboard.j");

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");

			checkApex(context, APEX_CURRENT, "with the current release's cutoff");
			configure(context, config -> config.setVersion(Features.VELOCITY_CUTOFF, GameVersion.V1_8_9));
			checkApex(context, APEX_1_8_9, "with 1.8.9's cutoff");

			boolean hostedFollows = server.computeOnServer(minecraft -> ServerRules.current().orElseThrow().isHosted()
					&& ServerRules.version(Features.VELOCITY_CUTOFF) == GameVersion.V1_8_9);
			check(hostedFollows, "the integrated server should follow the host's 1.8.9 choice");

			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(!VersionClient.config().enabled(), "the toggle key should turn the main toggle off");
			context.takeScreenshot("version-toggle-off");
			checkApex(context, APEX_CURRENT, "with the main toggle off");
			check(server.computeOnServer(minecraft -> ServerRules.version(Features.VELOCITY_CUTOFF)) == GameVersion.CURRENT,
					"with the main toggle off the integrated server should apply the current release");
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(VersionClient.config().enabled(), "the toggle key should turn the main toggle on again");
			checkApex(context, APEX_1_8_9, "with the main toggle on again");

			configure(context, config -> config.setMode(ConfigMode.DISABLED));
			checkApex(context, APEX_CURRENT, "in disabled mode");
			context.getInput().pressKey(toggleKey);
			context.waitTick();
			check(VersionClient.config().enabled(), "in disabled mode the toggle key should change nothing");
			configure(context, config -> config.setMode(ConfigMode.CUSTOM));

			checkOneConfigMode(context, server, toggleKey);
			checkCommandTree(server);
		}

		TestSupport.resetConfig(context);
		TestSupport.unbindKey(context, toggleKey);
	}

	/**
	 * When OneConfig is installed, OneConfig mode applies OneConfig's settings, which start with the main toggle off:
	 * the toggle key, a feature's drop-down, and the preset buttons on OneConfig's page change them there, the
	 * integrated server follows them, and the mod's own settings stay as they are. OneConfig's file follows every
	 * change. Restores OneConfig's defaults and custom mode afterwards.
	 */
	private static void checkOneConfigMode(final ClientGameTestContext context, final TestServerContext server,
			final KeyMapping toggleKey) {
		if (!OneConfigBridge.isAvailable()) {
			LOGGER.info("OneConfig is not installed, so OneConfig mode is not checked");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		VersionValues start = context.computeOnClient(client -> VersionValues.copyOf(VersionClient.config().effective()));
		check(start.equals(VersionValues.ONECONFIG_DEFAULTS), "OneConfig mode should start with OneConfig's defaults, was "
				+ start);
		// The custom settings still choose 1.8.9's cutoff with the main toggle on; OneConfig's toggle is off.
		checkApex(context, APEX_CURRENT, "in OneConfig mode with OneConfig's toggle off");

		context.getInput().pressKey(toggleKey);
		context.waitTick();
		check(oneConfig(context).enabled(), "in OneConfig mode the toggle key should turn on OneConfig's toggle");
		check(VersionClient.config().enabled(), "the toggle key should leave the custom toggle alone in OneConfig mode");
		checkApex(context, APEX_CURRENT, "with OneConfig's toggle on and its cutoff on the current release");

		Feature cutoff = Features.VELOCITY_CUTOFF;
		context.runOnClient(client -> OneConfigScreens.set(OneConfigBridge.versionProperty(cutoff), GameVersion.V1_8_9.id()));
		check(oneConfig(context).choices().get(cutoff) == GameVersion.V1_8_9, "OneConfig's drop-down should set the cutoff");
		context.runOnClient(client -> check(oneConfigChoices() == oneConfigChoices(),
				"OneConfig's choices should be kept while no setting changes, because every frame asks for them many times"));
		checkApex(context, APEX_1_8_9, "with 1.8.9's cutoff chosen in OneConfig");
		check(server.computeOnServer(minecraft -> ServerRules.version(cutoff)) == GameVersion.V1_8_9,
				"the integrated server should follow the cutoff chosen in OneConfig");
		checkSavedOneConfig(context, "the toggle on and 1.8.9's cutoff",
				saved -> saved.get(OneConfigBridge.ENABLED_PROPERTY).getAsBoolean()
						&& saved.get(OneConfigBridge.versionProperty(cutoff)).getAsString().equals(GameVersion.V1_8_9.id()));

		context.runOnClient(client -> OneConfigScreens.press(OneConfigBridge.presetProperty(GameVersion.CURRENT)));
		check(oneConfig(context).choices().equals(Choices.CURRENT), "OneConfig's current preset should set every feature to "
				+ "the current release, was " + oneConfig(context).choices());
		checkApex(context, APEX_CURRENT, "after OneConfig's current preset");
		context.runOnClient(client -> OneConfigScreens.press(OneConfigBridge.presetProperty(GameVersion.V1_7_10)));
		check(oneConfig(context).choices().equals(Choices.preset(GameVersion.V1_7_10)), "OneConfig's 1.7.10 preset should "
				+ "set every feature to how 1.7.10 behaved, was " + oneConfig(context).choices());
		context.runOnClient(client -> OneConfigScreens.press(OneConfigBridge.presetProperty(GameVersion.V1_8_9)));
		check(oneConfig(context).choices().equals(Choices.preset(GameVersion.V1_8_9)), "OneConfig's 1.8.9 preset should "
				+ "set every feature that offers 1.8.9 to it, was " + oneConfig(context).choices());
		checkApex(context, APEX_1_8_9, "after OneConfig's 1.8.9 preset");
		checkSavedOneConfig(context, "the 1.8.9 preset", saved -> Features.ALL.stream().allMatch(feature -> saved
				.get(OneConfigBridge.versionProperty(feature)).getAsString()
				.equals(Choices.preset(GameVersion.V1_8_9).get(feature).id())));
		check(VersionClient.config().choices().get(cutoff) == GameVersion.V1_8_9
						&& VersionClient.config().choices().get(Features.COLLISION_ORDER) == GameVersion.CURRENT,
				"OneConfig's presets should leave the custom settings alone, which are " + VersionClient.config().choices());

		context.runOnClient(client -> OneConfigScreens.set(OneConfigBridge.followServerProperty(cutoff), false));
		check(!oneConfig(context).followsServer(cutoff), "OneConfig's checkbox should decline the server's cutoff");
		checkSavedOneConfig(context, "the declined cutoff",
				saved -> !saved.get(OneConfigBridge.followServerProperty(cutoff)).getAsBoolean());

		check(oneConfig(context).enabled() && !oneConfig(context).swingOnClicks(),
				"OneConfig's swings on clicks should be off until they are turned on, whatever the main toggle is");
		context.runOnClient(client -> OneConfigScreens.set(OneConfigBridge.SWING_ON_CLICKS_PROPERTY, true));
		check(oneConfig(context).swingOnClicks() && !VersionClient.config().swingOnClicks(),
				"OneConfig's checkbox should turn on its own swings on clicks only");
		checkSavedOneConfig(context, "the swings on clicks",
				saved -> saved.get(OneConfigBridge.SWING_ON_CLICKS_PROPERTY).getAsBoolean());

		context.runOnClient(client -> {
			OneConfigScreens.set(OneConfigBridge.SWING_ON_CLICKS_PROPERTY, false);
			OneConfigScreens.press(OneConfigBridge.presetProperty(GameVersion.CURRENT));
			OneConfigScreens.set(OneConfigBridge.followServerProperty(cutoff), true);
		});
		context.getInput().pressKey(toggleKey);
		context.waitTick();
		VersionValues restored = context.computeOnClient(client -> VersionValues.copyOf(OneConfigBridge.settings().orElseThrow()));
		check(restored.equals(VersionValues.ONECONFIG_DEFAULTS), "OneConfig's defaults should be restored, was " + restored);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
		waitForResources(context);
	}

	private static Choices oneConfigChoices() {
		return OneConfigBridge.settings().orElseThrow().choices();
	}

	private static EditableSettings oneConfig(final ClientGameTestContext context) {
		return context.computeOnClient(client -> OneConfigBridge.settings().orElseThrow());
	}

	/**
	 * Waits until OneConfig's file holds what {@code saved} expects, and fails if it does not within
	 * {@link #ONECONFIG_SAVE_TICKS}. OneConfig writes its files a little after a save.
	 */
	private static void checkSavedOneConfig(final ClientGameTestContext context, final String what,
			final Predicate<JsonObject> saved) {
		for (int tick = 0; tick < ONECONFIG_SAVE_TICKS; tick++) {
			Optional<JsonObject> file = savedOneConfig();
			if (file.isPresent() && saved.test(file.get())) {
				LOGGER.info("OneConfig's file holds {}: {}", what, file.get());
				return;
			}
			context.waitTick();
		}
		throw new AssertionError("OneConfig's file should hold " + what + ", but holds " + savedOneConfig());
	}

	/**
	 * OneConfig's file of the mod's settings, wherever OneConfig keeps it in the config directory, with the settings of
	 * its groups next to the others.
	 */
	private static Optional<JsonObject> savedOneConfig() {
		try (Stream<Path> files = Files.walk(FabricLoader.getInstance().getConfigDir())) {
			Optional<Path> file = files.filter(path -> path.getFileName().toString().equals(OneConfigBridge.CONFIG_FILE_NAME))
					.findFirst();
			if (file.isEmpty()) {
				return Optional.empty();
			}
			JsonObject settings = new JsonObject();
			JsonParser.parseString(Files.readString(file.get())).getAsJsonObject().asMap().forEach((id, value) -> {
				if (value.isJsonObject()) {
					value.getAsJsonObject().asMap().forEach(settings::add);
				} else {
					settings.add(id, value);
				}
			});
			return Optional.of(settings);
		} catch (IOException | RuntimeException e) {
			return Optional.empty();
		}
	}

	/** The subcommands are merged into vanilla's {@code /version}, which keeps its own output. */
	private static void checkCommandTree(final TestServerContext server) {
		server.runOnServer(minecraft -> {
			CommandNode<CommandSourceStack> version = CapturedCommands.latest().getRoot().getChild("version");
			check(version != null, "the version command should exist");
			check(version.getCommand() != null, "vanilla's /version should still run without arguments");
			Set<String> children = version.getChildren().stream().map(CommandNode::getName).collect(Collectors.toSet());
			check(children.equals(Set.of("rules", "set", "preset", "reload")), "unexpected subcommands " + children);
		});
	}
}
