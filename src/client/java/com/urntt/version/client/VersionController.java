package com.urntt.version.client;

import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionSettings;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.Kind;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Decides which version each feature follows on the client right now. It is the only place that combines the
 * settings of the configuration mode, the current {@link Scene}, the multiplayer mode, and the suggestions of a server
 * with the mod or of an old server ViaFabricPlus connects to. Settings without scene rules allow every scene and reset
 * nothing.
 *
 * <ul>
 *   <li>While the main toggle is off, or in disabled mode, every feature follows the current release.</li>
 *   <li>{@linkplain Kind#DISPLAY Display} features always follow the player's own version.</li>
 *   <li>The other features follow the player's own version in singleplayer, the server's suggestion on a server with
 *       the mod unless the player declined it, and on a server without the mod the player's own version only where
 *       the multiplayer mode allows that server.</li>
 *   <li>While ViaFabricPlus connects to a server older than or equal to 1.8.x, that server suggests the preset of
 *       1.8.9, or of 1.7.10 if it is older than 1.8, and on any server ViaFabricPlus connects to, the features it
 *       already emulates follow the current release, of every kind, so they are not applied twice.</li>
 * </ul>
 */
public final class VersionController {
	/** Outcome of {@link #toggle()}. */
	public enum ToggleResult {
		ENABLED,
		DISABLED,
		/** Disabled mode is selected, so nothing was changed. */
		UNAVAILABLE
	}

	/** No ViaFabricPlus: no server counts as an old one, and nothing is left to it. */
	private static final ViaFabricPlusBridge.Target NO_VIA_FABRIC_PLUS = new ViaFabricPlusBridge.Target() {
		@Override
		public Optional<GameVersion> legacyVersion() {
			return Optional.empty();
		}

		@Override
		public boolean emulates(final Feature feature) {
			return false;
		}
	};

	private final Supplier<VersionSettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private final ViaFabricPlusBridge.Target viaFabricPlus;
	/** The presets that stand for the suggestions of old servers, by version, computed once. */
	private final Map<GameVersion, Choices> legacySuggestions = new EnumMap<>(GameVersion.class);
	private Scene scene = Scene.NONE;
	/** The versions the server suggested, or {@code null} while the server has not shown that it has the mod. */
	private @Nullable Choices suggestions;
	private boolean worldJoinedSinceStart = false;
	/** The rules and the server {@link #allowed} was decided for; every frame asks many times. */
	private @Nullable SceneRules decidedRules;
	private Scene decidedServer = Scene.NONE;
	private boolean allowed;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 */
	public VersionController(final Supplier<VersionSettings> settings, final Supplier<Optional<EditableSettings>> editable) {
		this(settings, editable, NO_VIA_FABRIC_PLUS);
	}

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 * @param viaFabricPlus what ViaFabricPlus does for the server it connects to
	 */
	public VersionController(final Supplier<VersionSettings> settings, final Supplier<Optional<EditableSettings>> editable,
			final ViaFabricPlusBridge.Target viaFabricPlus) {
		this.settings = settings;
		this.editable = editable;
		this.viaFabricPlus = viaFabricPlus;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. Restores the scene's default of the main toggle if a reset rule applies:
	 * always with "reset on world exit", and for the first world since the game started with "reset on game exit".
	 * Applying the reset on join instead of on exit lets it pick the next scene's default and also works after a
	 * crash.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		// A new connection starts without suggestions. The server sends them only after the login, which comes first.
		this.suggestions = null;
		if (scene instanceof Scene.None) {
			return;
		}

		boolean firstWorld = !this.worldJoinedSinceStart;
		this.worldJoinedSinceStart = true;
		this.editable.get().ifPresent(settings -> {
			SceneRules rules = settings.sceneRules();
			if (rules != null && (rules.resetOnWorldExit() || (rules.resetOnGameExit() && firstWorld))) {
				settings.setEnabled(scene instanceof Scene.Singleplayer
						? rules.singleplayerDefault()
						: rules.multiplayerDefault());
			}
		});
	}

	/** Called when the player leaves a world. The next server has to show again that it has the mod. */
	public void onDisconnect() {
		this.scene = Scene.NONE;
		this.suggestions = null;
	}

	/** Called when the server, which has the mod, sends the versions it applies. */
	public void setSuggestions(final Choices suggestions) {
		this.suggestions = suggestions;
	}

	/**
	 * The versions the server suggests: those a server with the mod sent, or, while ViaFabricPlus connects to a server
	 * older than or equal to 1.8.x, the preset of the version that server expects.
	 */
	public Optional<Choices> suggestions() {
		return Optional.ofNullable(this.effectiveSuggestions());
	}

	/** The version of {@code feature} that the server the player is on applies, as far as the mod knows. */
	public GameVersion serverVersion(final Feature feature) {
		if (!(this.scene instanceof Scene.Multiplayer)) {
			return this.version(feature);
		}
		Choices suggested = this.effectiveSuggestions();
		return suggested == null ? GameVersion.CURRENT : suggested.get(feature);
	}

	/** The version {@code feature} follows on the client right now. */
	public GameVersion version(final Feature feature) {
		VersionSettings settings = this.settings.get();
		if (!settings.enabled()) {
			return GameVersion.CURRENT;
		}
		if (this.scene instanceof Scene.Multiplayer && this.viaFabricPlus.emulates(feature)) {
			// ViaFabricPlus already reproduces this for the server it connects to, so it is not applied twice.
			return GameVersion.CURRENT;
		}
		GameVersion own = settings.choices().get(feature);
		if (feature.kind() == Kind.DISPLAY) {
			return own;
		}
		return switch (this.scene) {
			case Scene.None none -> own;
			case Scene.Singleplayer singleplayer -> own;
			case Scene.Multiplayer multiplayer -> {
				Choices suggested = this.effectiveSuggestions();
				if (suggested != null) {
					yield settings.followsServer(feature) ? suggested.get(feature) : own;
				}
				yield this.allowsServerWithoutMod(settings, multiplayer) ? own : GameVersion.CURRENT;
			}
		};
	}

	/**
	 * Whether clicks during an item's use swing the arm right now: only with 1.7.10's swing during uses, without which the
	 * player would not see it.
	 */
	public boolean swingsOnClicks() {
		return this.settings.get().swingOnClicks() && this.version(Features.SWING_WHILE_USING) == GameVersion.V1_7_10;
	}

	/**
	 * Whether the multiplayer mode rules out the current server for the movement, timing, and server-rule features:
	 * the player is on a server that suggests no versions, and the multiplayer mode does not allow it.
	 */
	public boolean isLimited() {
		return this.scene instanceof Scene.Multiplayer multiplayer && this.effectiveSuggestions() == null
				&& !this.allowsServerWithoutMod(this.settings.get(), multiplayer);
	}

	/** The suggestions of a server with the mod, else those an old server stands for, else none. */
	private @Nullable Choices effectiveSuggestions() {
		if (this.suggestions != null || !(this.scene instanceof Scene.Multiplayer)) {
			return this.suggestions;
		}
		return this.viaFabricPlus.legacyVersion()
				.map(version -> this.legacySuggestions.computeIfAbsent(version, Choices::preset))
				.orElse(null);
	}

	/**
	 * The versions an integrated server hosted by this client applies: the player's own, or the current release for
	 * every feature while the main toggle is off.
	 */
	public Choices hostChoices() {
		VersionSettings settings = this.settings.get();
		return settings.enabled() ? settings.choices() : Choices.CURRENT;
	}

	/**
	 * Flips and saves the main toggle in the settings of the configuration mode. Disabled mode changes nothing. On a
	 * server the multiplayer mode rules out, the toggle still changes the display features, so it is not blocked.
	 */
	public ToggleResult toggle() {
		Optional<EditableSettings> editable = this.editable.get();
		if (editable.isEmpty()) {
			return ToggleResult.UNAVAILABLE;
		}
		EditableSettings settings = editable.get();
		boolean enabled = !settings.enabled();
		settings.setEnabled(enabled);
		return enabled ? ToggleResult.ENABLED : ToggleResult.DISABLED;
	}

	private boolean allowsServerWithoutMod(final VersionSettings settings, final Scene.Multiplayer server) {
		SceneRules rules = settings.sceneRules();
		if (rules == null) {
			return true;
		}
		if (rules != this.decidedRules || server != this.decidedServer) {
			this.allowed = switch (rules.multiplayerMode()) {
				case DISABLED -> false;
				case WHITELIST -> isListed(rules.servers(), server.address());
				case BLACKLIST -> !isListed(rules.servers(), server.address());
			};
			this.decidedRules = rules;
			this.decidedServer = server;
		}
		return this.allowed;
	}

	private static boolean isListed(final List<String> servers, final @Nullable String address) {
		return address != null && servers.stream().anyMatch(entry -> ServerAddresses.matches(entry, address));
	}
}
