package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;

import com.urntt.version.client.Scene;
import com.urntt.version.client.ServerAddresses;
import com.urntt.version.client.VersionController;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.client.config.ConfigMode;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.MultiplayerMode;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionSettings;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.Kind;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Checks the rules that do not need a world: server address matching, choices and presets, the controller's decision
 * for each kind of feature in each scene, and reading and writing the configuration file.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionLogicGameTest implements FabricClientGameTest {
	private static final Feature DISPLAY = new Feature("test_display", Category.CAMERA, Kind.DISPLAY,
			List.of(GameVersion.V1_8_9, GameVersion.CURRENT));
	private static final Feature CLIENT_FEEL = new Feature("test_client_feel", Category.MOVEMENT, Kind.CLIENT_FEEL,
			List.of(GameVersion.V1_8_9, GameVersion.CURRENT));
	private static final Feature SERVER_RULE = new Feature("test_server_rule", Category.SERVER_RULES, Kind.SERVER_RULE,
			List.of(GameVersion.V1_8_9, GameVersion.CURRENT));
	private static final Choices ALL_OLD = Choices.of(Map.of(
			DISPLAY, GameVersion.V1_8_9, CLIENT_FEEL, GameVersion.V1_8_9, SERVER_RULE, GameVersion.V1_8_9));

	@Override
	public void runTest(final ClientGameTestContext context) {
		checkServerAddresses();
		checkChoices();
		checkController();
		checkConfigFile();
		TestSupport.LOGGER.info("Logic checks passed");
	}

	private static void checkServerAddresses() {
		check(ServerAddresses.matches("localhost", "localhost:25565"), "an entry without a port matches any port");
		check(ServerAddresses.matches("MC.Example.com", "mc.example.com"), "host names match case-insensitively");
		check(ServerAddresses.matches("mc.example.com:25566", "mc.example.com:25566"), "a port in the entry must match");
		check(!ServerAddresses.matches("mc.example.com:25566", "mc.example.com"), "the default port differs from 25566");
		check(!ServerAddresses.isValid("not a host"), "an address with a space is invalid");
	}

	private static void checkChoices() {
		Choices preset = Choices.preset(GameVersion.V1_8_9);
		Choices older = Choices.preset(GameVersion.V1_7_10);
		for (Feature feature : Features.ALL) {
			// A feature without a 1.8.9 version behaves in 1.8.9 like the current release, so the preset leaves it there.
			GameVersion expected = feature.supports(GameVersion.V1_8_9) ? GameVersion.V1_8_9 : GameVersion.CURRENT;
			check(preset.get(feature) == expected, "the 1.8.9 preset should set " + feature.id() + " to " + expected.id());
			// Without a 1.7.10 version, 1.7.10 behaves like 1.8.9, except where 1.8.9 changed something for a while. It
			// leaves a behavior alone that was an option in 1.7.10.
			GameVersion expectedOlder = feature.likeCurrent().contains(GameVersion.V1_7_10) ? GameVersion.CURRENT
					: feature.supports(GameVersion.V1_7_10) ? GameVersion.V1_7_10 : expected;
			check(older.get(feature) == expectedOlder, "the 1.7.10 preset should set " + feature.id() + " to " + expectedOlder.id()
					+ ", but set it to " + older.get(feature).id());
			check(Choices.CURRENT.get(feature) == GameVersion.CURRENT, "no choice means the current release");
		}
		check(Features.ALL.stream().anyMatch(feature -> !feature.supports(GameVersion.V1_8_9)),
				"some features should offer 1.7.10 and not 1.8.9");
		check(older.get(Features.KNOCKBACK) == GameVersion.V1_7_10 && older.get(Features.SWEEP) == GameVersion.V1_8_9
				&& older.get(Features.TARGET_LAG) == GameVersion.CURRENT,
				"the 1.7.10 preset should combine all three versions, was " + older);
		check(older.get(Features.FLAT_DROPPED_ITEMS) == GameVersion.CURRENT, "the 1.7.10 preset should leave dropped flat items alone, "
				+ "because 1.7.10 only drew them as sprites with an option");
		check(Choices.of(Map.of(Features.MINING_WHILE_USING, GameVersion.V1_8_9)).equals(Choices.CURRENT),
				"a version a feature does not offer is left out");
		check(Choices.preset(GameVersion.CURRENT).equals(Choices.CURRENT), "the current preset is vanilla");

		Choices read = Choices.fromIds(Map.of(
				Features.VELOCITY_CUTOFF.id(), GameVersion.V1_8_9.id(),
				"no_such_feature", GameVersion.V1_8_9.id()));
		check(read.get(Features.VELOCITY_CUTOFF) == GameVersion.V1_8_9, "a known feature id is read");
		check(Choices.fromIds(Map.of(Features.VELOCITY_CUTOFF.id(), "0.1")).equals(Choices.CURRENT),
				"an unknown version id counts as the current release");
		Map<String, String> expectedIds = new java.util.LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			expectedIds.put(feature.id(), (feature == Features.VELOCITY_CUTOFF ? GameVersion.V1_8_9 : GameVersion.CURRENT).id());
		}
		check(read.toIds().equals(expectedIds), "ids list every feature of the registry and nothing else, was " + read.toIds());
	}

	private static void checkController() {
		SceneRules disabled = new SceneRules(true, true, false, false, MultiplayerMode.DISABLED, List.of());
		VersionValues old = new VersionValues(true, disabled, ALL_OLD, Set.of(), false);
		AtomicReference<VersionSettings> settings = new AtomicReference<>(old);
		VersionController controller = new VersionController(settings::get, Optional::empty);

		controller.onJoin(Scene.SINGLEPLAYER);
		expect(controller, GameVersion.V1_8_9, GameVersion.V1_8_9, GameVersion.V1_8_9, "in singleplayer");
		check(controller.hostChoices().get(SERVER_RULE) == GameVersion.V1_8_9, "an integrated server follows the host");

		controller.onJoin(Scene.multiplayer("mc.example.com"));
		expect(controller, GameVersion.V1_8_9, GameVersion.CURRENT, GameVersion.CURRENT,
				"on a server without the mod that the multiplayer mode rules out");
		check(controller.isLimited(), "a ruled-out server limits the features");

		settings.set(new VersionValues(true, withMode(MultiplayerMode.WHITELIST, "mc.example.com"), ALL_OLD, Set.of(), false));
		expect(controller, GameVersion.V1_8_9, GameVersion.V1_8_9, GameVersion.V1_8_9, "on a whitelisted server");
		check(!controller.isLimited(), "a whitelisted server does not limit the features");
		settings.set(new VersionValues(true, withMode(MultiplayerMode.BLACKLIST, "mc.example.com"), ALL_OLD, Set.of(), false));
		expect(controller, GameVersion.V1_8_9, GameVersion.CURRENT, GameVersion.CURRENT, "on a blacklisted server");
		settings.set(new VersionValues(true, withMode(MultiplayerMode.BLACKLIST, "other.example.com"), ALL_OLD, Set.of(), false));
		expect(controller, GameVersion.V1_8_9, GameVersion.V1_8_9, GameVersion.V1_8_9, "on a server not in the blacklist");
		controller.onJoin(Scene.multiplayer("other.example.com"));
		expect(controller, GameVersion.V1_8_9, GameVersion.CURRENT, GameVersion.CURRENT,
				"after moving to a blacklisted server with the same settings");

		settings.set(old);
		controller.setSuggestions(Choices.of(Map.of(SERVER_RULE, GameVersion.V1_8_9)));
		expect(controller, GameVersion.V1_8_9, GameVersion.CURRENT, GameVersion.V1_8_9,
				"on a server with the mod that suggests 1.8.9 for one feature only");
		check(!controller.isLimited(), "a server with the mod is never limited by the multiplayer mode");

		settings.set(new VersionValues(true, disabled, ALL_OLD, Set.of(CLIENT_FEEL), false));
		expect(controller, GameVersion.V1_8_9, GameVersion.V1_8_9, GameVersion.V1_8_9,
				"after declining the server's suggestion for the client feel feature");

		settings.set(VersionValues.DISABLED);
		expect(controller, GameVersion.CURRENT, GameVersion.CURRENT, GameVersion.CURRENT, "with the main toggle off");
		check(controller.hostChoices().equals(Choices.CURRENT), "with the main toggle off the host applies vanilla");

		controller.onDisconnect();
		check(controller.suggestions().isEmpty(), "leaving a server forgets its suggestions");

		checkViaFabricPlus();
		checkSwingOnClicks();
		checkResets();
	}

	/**
	 * While ViaFabricPlus connects to an old server, that server suggests the 1.8.9 preset, and what ViaFabricPlus
	 * emulates itself follows the current release.
	 */
	private static void checkViaFabricPlus() {
		Feature emulated = Features.VELOCITY_CUTOFF;
		Feature emulatedDisplay = Features.OWN_SNEAK_OFFSET;
		Feature suggested = Features.CREATIVE_REACH;
		Feature display = Features.BOB_PITCH;
		AtomicReference<Optional<GameVersion>> legacy = new AtomicReference<>(Optional.of(GameVersion.V1_8_9));
		ViaFabricPlusBridge.Target target = new ViaFabricPlusBridge.Target() {
			@Override
			public Optional<GameVersion> legacyVersion() {
				return legacy.get();
			}

			@Override
			public boolean emulates(final Feature feature) {
				return feature == emulated || feature == emulatedDisplay;
			}
		};
		// The multiplayer mode rules every server out, and the player chose the current release for the movement features.
		Choices own = Choices.of(Map.of(emulatedDisplay, GameVersion.V1_8_9, display, GameVersion.V1_8_9));
		VersionValues followed = new VersionValues(true,
				new SceneRules(true, true, false, false, MultiplayerMode.DISABLED, List.of()), own, Set.of(), false);
		AtomicReference<VersionSettings> settings = new AtomicReference<>(followed);
		VersionController controller = new VersionController(settings::get, Optional::empty, target);

		controller.onJoin(Scene.SINGLEPLAYER);
		check(controller.suggestions().isEmpty(), "ViaFabricPlus's target suggests nothing in singleplayer");
		check(controller.version(emulatedDisplay) == GameVersion.V1_8_9,
				"ViaFabricPlus emulates nothing in singleplayer, so the player's own version applies");

		controller.onJoin(Scene.multiplayer("mc.example.com"));
		check(controller.suggestions().equals(Optional.of(Choices.preset(GameVersion.V1_8_9))),
				"an old server suggests the 1.8.9 preset, was " + controller.suggestions());
		check(!controller.isLimited(), "the multiplayer mode does not limit an old server, which suggests its version");
		check(controller.version(suggested) == GameVersion.V1_8_9, "an old server's suggestion applies");
		check(controller.version(emulated) == GameVersion.CURRENT,
				"a suggested feature ViaFabricPlus emulates is left to it");
		check(controller.version(emulatedDisplay) == GameVersion.CURRENT,
				"a display feature ViaFabricPlus emulates is left to it");
		check(controller.version(display) == GameVersion.V1_8_9 && controller.version(Features.HURT_TILT) == GameVersion.CURRENT,
				"the other display features follow the player's own versions");

		settings.set(new VersionValues(true, followed.sceneRules(), own, Set.of(suggested), false));
		check(controller.version(suggested) == GameVersion.CURRENT, "an old server's suggestion can be declined");
		settings.set(followed);

		controller.setSuggestions(Choices.CURRENT);
		check(controller.version(suggested) == GameVersion.CURRENT,
				"the suggestions of a server with the mod come before those ViaFabricPlus's target stands for");

		controller.onJoin(Scene.multiplayer("mc.example.com"));
		legacy.set(Optional.empty());
		check(controller.suggestions().isEmpty() && controller.isLimited(),
				"a newer server ViaFabricPlus connects to suggests nothing, and the multiplayer mode limits it");
		check(controller.version(emulatedDisplay) == GameVersion.CURRENT,
				"what ViaFabricPlus emulates for a newer server is left to it too");
	}

	/** Swings on clicks only apply with 1.7.10's swing during uses, which shows them, and while the mod is on. */
	private static void checkSwingOnClicks() {
		AtomicReference<VersionSettings> settings = new AtomicReference<>();
		VersionController controller = new VersionController(settings::get, Optional::empty);
		controller.onJoin(Scene.multiplayer("mc.example.com"));
		Choices shown = Choices.CURRENT.with(Features.SWING_WHILE_USING, GameVersion.V1_7_10);
		settings.set(new VersionValues(true, SceneRules.DEFAULTS, shown, Set.of(), true));
		check(controller.swingsOnClicks(), "clicks should swing the arm once chosen, on every server");
		settings.set(new VersionValues(true, SceneRules.DEFAULTS, shown, Set.of(), false));
		check(!controller.swingsOnClicks(), "clicks should not swing the arm unless chosen");
		settings.set(new VersionValues(true, SceneRules.DEFAULTS, Choices.CURRENT, Set.of(), true));
		check(!controller.swingsOnClicks(), "clicks should not swing the arm where the swing would not show");
		settings.set(new VersionValues(false, SceneRules.DEFAULTS, shown, Set.of(), true));
		check(!controller.swingsOnClicks(), "clicks should not swing the arm while the main toggle is off");
	}

	/** The reset rules restore the scene's default of the main toggle on join. */
	private static void checkResets() {
		AtomicReference<Boolean> enabled = new AtomicReference<>(false);
		SceneRules rules = new SceneRules(true, false, true, false, MultiplayerMode.DISABLED, List.of());
		EditableSettings editable = new EditableSettings() {
			@Override
			public boolean enabled() {
				return enabled.get();
			}

			@Override
			public void setEnabled(final boolean value) {
				enabled.set(value);
			}

			@Override
			public SceneRules sceneRules() {
				return rules;
			}

			@Override
			public Choices choices() {
				return ALL_OLD;
			}

			@Override
			public boolean followsServer(final Feature feature) {
				return true;
			}

			@Override
			public boolean swingOnClicks() {
				return false;
			}
		};
		VersionController controller = new VersionController(() -> editable, () -> Optional.of(editable));
		controller.onJoin(Scene.SINGLEPLAYER);
		check(enabled.get(), "reset on world exit should restore the singleplayer default (on)");
		controller.onJoin(Scene.multiplayer("mc.example.com"));
		check(!enabled.get(), "reset on world exit should restore the server default (off)");
		check(controller.toggle() == VersionController.ToggleResult.ENABLED && enabled.get(), "the toggle flips the state");
	}

	private static SceneRules withMode(final MultiplayerMode mode, final String server) {
		return new SceneRules(true, true, false, false, mode, List.of(server));
	}

	private static void expect(final VersionController controller, final GameVersion display,
			final GameVersion clientFeel, final GameVersion serverRule, final String situation) {
		check(controller.version(DISPLAY) == display, "display feature " + situation + ": expected " + display
				+ ", got " + controller.version(DISPLAY));
		check(controller.version(CLIENT_FEEL) == clientFeel, "client feel feature " + situation + ": expected "
				+ clientFeel + ", got " + controller.version(CLIENT_FEEL));
		check(controller.version(SERVER_RULE) == serverRule, "server rule feature " + situation + ": expected "
				+ serverRule + ", got " + controller.version(SERVER_RULE));
	}

	private static void checkConfigFile() {
		Path path = FabricLoader.getInstance().getConfigDir().resolve("version-logic-test.json");
		try {
			Files.deleteIfExists(path);
			VersionConfig fresh = VersionConfig.load(path);
			// Without a choice, OneConfig mode applies while OneConfig is installed and custom mode otherwise.
			ConfigMode unchosen = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
			check(fresh.storedMode() == null && fresh.effectiveMode() == unchosen,
					"a new file has no chosen mode and applies " + unchosen + " mode, was " + fresh.effectiveMode());
			check(VersionValues.copyOf(fresh).equals(VersionValues.DEFAULTS),
					"a new file holds the defaults, was " + VersionValues.copyOf(fresh));
			check(Files.readString(path).contains(Features.VELOCITY_CUTOFF.id()), "a new file lists every feature");

			Files.writeString(path, """
					{
					  "mode": "no_such_mode",
					  "enabled": false,
					  "features": {
					    "velocity_cutoff": {"version": "1.8.9", "followServer": false},
					    "no_such_feature": {"version": "1.8.9"}
					  },
					  "swingOnClicks": true,
					  "multiplayerMode": "no_such_mode",
					  "servers": [" mc.example.com ", "", null]
					}
					""");
			VersionConfig read = VersionConfig.load(path);
			check(read.storedMode() == null, "an unknown mode counts as no choice");
			check(!read.enabled(), "the main toggle is read");
			check(read.choices().get(Features.VELOCITY_CUTOFF) == GameVersion.V1_8_9, "a feature's version is read");
			check(!read.followsServer(Features.VELOCITY_CUTOFF), "a feature's follow server setting is read");
			check(read.swingOnClicks(), "swings on clicks are read");
			check(read.multiplayerMode() == SceneRules.DEFAULTS.multiplayerMode(), "an unknown multiplayer mode is the default");
			check(read.servers().equals(List.of("mc.example.com")), "the server list is tidied, was " + read.servers());

			// Every frame asks for the choices many times, so they are only built when a setting changes.
			check(read.choices() == read.choices() && read.sceneRules() == read.sceneRules(),
					"the choices and scene rules are kept while no setting changes");
			read.setMultiplayerMode(MultiplayerMode.WHITELIST);
			check(read.sceneRules().multiplayerMode() == MultiplayerMode.WHITELIST, "the scene rules follow a changed mode");
			read.setVersion(Features.STEP_UP, GameVersion.V1_8_9);
			check(read.choices().get(Features.STEP_UP) == GameVersion.V1_8_9, "the choices follow a changed version");
			read.applyPreset(GameVersion.CURRENT);
			check(read.choices().equals(Choices.CURRENT), "the choices follow a preset, were " + read.choices());
			VersionConfig reread = VersionConfig.load(path);
			check(reread.choices().equals(Choices.CURRENT), "a preset is saved");
			check(!reread.followsServer(Features.VELOCITY_CUTOFF), "a preset leaves follow server alone");
			check(reread.swingOnClicks(), "a preset leaves swings on clicks alone");
			read.setSwingOnClicks(false);
			check(!VersionConfig.load(path).swingOnClicks(), "swings on clicks are saved");
			check(Files.readString(path).contains("no_such_feature"), "settings of unknown features are kept");

			Files.writeString(path, """
					{"mode": "oneconfig"}
					""");
			VersionConfig oneConfig = VersionConfig.load(path);
			ConfigMode stored = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
			check(oneConfig.storedMode() == ConfigMode.ONECONFIG && oneConfig.effectiveMode() == stored,
					"a stored OneConfig mode is kept and applies " + stored + " mode, was " + oneConfig.effectiveMode());

			LogWatch.expect("^Failed to read config file .*version-logic-test\\.json");
			Files.writeString(path, "{ not json");
			VersionConfig broken = VersionConfig.load(path);
			check(VersionValues.copyOf(broken).equals(VersionValues.DEFAULTS), "an unreadable file means defaults");
			check(Files.readString(path).equals("{ not json"), "an unreadable file is left untouched until a change");
			Files.deleteIfExists(path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
