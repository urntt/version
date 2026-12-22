package com.urntt.version.client.config;

import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.util.Set;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

/**
 * An immutable set of settings.
 *
 * @param enabled the main toggle
 * @param sceneRules where the movement, timing, and server-rule features may be active and what a reset restores, or
 *     {@code null} for everywhere and nothing
 * @param choices the player's own version for each feature
 * @param declined the features that keep the player's own version on servers with the mod
 * @param swingOnClicks whether clicks during an item's use swing the arm on the player's screen
 */
public record VersionValues(boolean enabled, @Nullable SceneRules sceneRules, Choices choices, Set<Feature> declined,
		boolean swingOnClicks) implements VersionSettings {
	/** The defaults of the mod's own settings: everything on the current release, following the server. */
	public static final VersionValues DEFAULTS = new VersionValues(true, SceneRules.DEFAULTS, Choices.CURRENT, Set.of(),
			false);

	/**
	 * The defaults of the settings registered with OneConfig: the custom defaults without scene rules, and the main
	 * toggle off, because OneConfig mode applies the features on every server once it is on.
	 */
	public static final VersionValues ONECONFIG_DEFAULTS = new VersionValues(false, null, Choices.CURRENT, Set.of(), false);

	/** Applied in disabled mode: the main toggle is off, so every feature behaves like the current release. */
	public static final VersionValues DISABLED = new VersionValues(false, SceneRules.DEFAULTS, Choices.CURRENT, Set.of(),
			false);

	public VersionValues {
		declined = Set.copyOf(declined);
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return !this.declined.contains(feature);
	}

	/** Copies the current values of {@code settings}. */
	public static VersionValues copyOf(final VersionSettings settings) {
		return new VersionValues(settings.enabled(), settings.sceneRules(), settings.choices(),
				Features.ALL.stream().filter(feature -> !settings.followsServer(feature)).collect(Collectors.toSet()),
				settings.swingOnClicks());
	}
}
