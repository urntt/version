package com.urntt.version.client.config;

import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import org.jspecify.annotations.Nullable;

/**
 * The values the mod reads. Implemented by the mod's own configuration and by the constant {@link VersionValues}
 * sets.
 */
public interface VersionSettings {
	/** The main toggle: while it is off, every feature behaves like the current release. */
	boolean enabled();

	/**
	 * Where the movement, timing, and server-rule features may be active on servers without the mod, and what a reset
	 * restores, or {@code null} if they may be active everywhere and nothing is reset.
	 */
	@Nullable SceneRules sceneRules();

	/** The player's own version for each feature. */
	Choices choices();

	/** Whether {@code feature} follows the version a server with the mod suggests, instead of the player's own. */
	boolean followsServer(Feature feature);

	/**
	 * Whether clicks during an item's use swing the arm, on the player's own screen only. No Minecraft version did this,
	 * so it is not one of the features; it only applies with 1.7.10's {@code Features.SWING_WHILE_USING}.
	 */
	boolean swingOnClicks();
}
