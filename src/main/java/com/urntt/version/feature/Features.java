package com.urntt.version.feature;

import java.util.List;
import java.util.Optional;

/**
 * Every feature the mod offers. This list is the single source of the features: the settings, the screen, the
 * network sync, the command, and the tests all read it. {@code docs/behavior.md} records how each one behaves in each
 * version and where that behavior lives in the game's code.
 */
public final class Features {
	/**
	 * When a small velocity counts as zero: each axis below 0.005 in 1.8.9, a horizontal speed below 0.003 now. It sets
	 * the highest jump (1.24919 blocks in 1.8.9, 1.25220 now) and how far the player slides after letting go.
	 */
	public static final Feature VELOCITY_CUTOFF = Feature.of("velocity_cutoff", Category.MOVEMENT, Kind.CLIENT_FEEL);

	public static final List<Feature> ALL = List.of(VELOCITY_CUTOFF);

	private Features() {
	}

	public static Optional<Feature> byId(final String id) {
		return ALL.stream().filter(feature -> feature.id().equals(id)).findFirst();
	}
}
