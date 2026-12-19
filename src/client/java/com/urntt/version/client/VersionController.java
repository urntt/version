package com.urntt.version.client;

import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.VersionSettings;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.feature.Kind;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Decides which version each feature follows on the client right now. It is the only place that combines the
 * settings of the configuration mode, the current {@link Scene}, the multiplayer mode, and the suggestions of a server
 * with the mod. Settings without scene rules allow every scene and reset nothing.
 *
 * <ul>
 *   <li>While the main toggle is off, or in disabled mode, every feature follows the current release.</li>
 *   <li>{@linkplain Kind#DISPLAY Display} features always follow the player's own version.</li>
 *   <li>The other features follow the player's own version in singleplayer, the server's suggestion on a server with
 *       the mod unless the player declined it, and on a server without the mod the player's own version only where
 *       the multiplayer mode allows that server.</li>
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

	private final Supplier<VersionSettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private Scene scene = Scene.NONE;
	/** The versions the server suggested, or {@code null} while the server has not shown that it has the mod. */
	private @Nullable Choices suggestions;
	private boolean worldJoinedSinceStart = false;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle key and the reset rules change right now, or none if nothing may change
	 *                 them
	 */
	public VersionController(final Supplier<VersionSettings> settings, final Supplier<Optional<EditableSettings>> editable) {
		this.settings = settings;
		this.editable = editable;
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

	/** The versions the server suggested, if it has the mod. */
	public Optional<Choices> suggestions() {
		return Optional.ofNullable(this.suggestions);
	}

	/** The version {@code feature} follows on the client right now. */
	public GameVersion version(final Feature feature) {
		VersionSettings settings = this.settings.get();
		if (!settings.enabled()) {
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
				if (this.suggestions != null) {
					yield settings.followsServer(feature) ? this.suggestions.get(feature) : own;
				}
				yield this.allowsServerWithoutMod(settings, multiplayer) ? own : GameVersion.CURRENT;
			}
		};
	}

	/**
	 * Whether the multiplayer mode rules out the current server for the movement, timing, and server-rule features:
	 * the player is on a server that has not shown that it has the mod, and the multiplayer mode does not allow it.
	 */
	public boolean isLimited() {
		return this.scene instanceof Scene.Multiplayer multiplayer && this.suggestions == null
				&& !this.allowsServerWithoutMod(this.settings.get(), multiplayer);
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
		return rules == null || switch (rules.multiplayerMode()) {
			case DISABLED -> false;
			case WHITELIST -> isListed(rules.servers(), server.address());
			case BLACKLIST -> !isListed(rules.servers(), server.address());
		};
	}

	private static boolean isListed(final List<String> servers, final @Nullable String address) {
		return address != null && servers.stream().anyMatch(entry -> ServerAddresses.matches(entry, address));
	}
}
