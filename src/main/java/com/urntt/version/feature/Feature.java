package com.urntt.version.feature;

import java.util.List;

/**
 * One low-level behavior that differs between Minecraft versions and can be chosen on its own.
 *
 * @param id       the id used in configuration files, network payloads, commands, and translation keys
 * @param category the section of the settings screen the feature is listed in
 * @param kind     where the feature applies and who decides which version it follows
 * @param versions the versions whose behavior the feature can reproduce, in release order, ending with
 *                 {@link GameVersion#CURRENT}
 */
public record Feature(String id, Category category, Kind kind, List<GameVersion> versions) {
	public Feature {
		versions = List.copyOf(versions);
		if (versions.isEmpty() || versions.getLast() != GameVersion.CURRENT) {
			throw new IllegalArgumentException("Feature " + id + " must end with the current version: " + versions);
		}
	}

	/** A feature with the two versions the first releases offer: 1.8.9 and the current release. */
	static Feature of(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, List.of(GameVersion.V1_8_9, GameVersion.CURRENT));
	}

	/**
	 * A feature with an older version and the current release, for a behavior that changed before 1.8.9: 1.8.9 behaves
	 * like the current release, so the 1.8.9 preset leaves the feature at the current release.
	 */
	static Feature of(final String id, final Category category, final Kind kind, final GameVersion older) {
		return new Feature(id, category, kind, List.of(older, GameVersion.CURRENT));
	}

	public boolean supports(final GameVersion version) {
		return this.versions.contains(version);
	}

	/** The translation key of the feature's name. */
	public String nameKey() {
		return "feature.version." + this.id;
	}

	/** The translation key of what the feature changes, shown in its tooltip. */
	public String descriptionKey() {
		return this.nameKey() + ".description";
	}

	/** The translation key of how the feature behaves in {@code version}. */
	public String behaviorKey(final GameVersion version) {
		return this.nameKey() + "." + version.id();
	}
}
