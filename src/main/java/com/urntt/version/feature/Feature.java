package com.urntt.version.feature;

import java.util.List;
import java.util.Set;

/**
 * One low-level behavior that differs between Minecraft versions and can be chosen on its own.
 *
 * @param id       the id used in configuration files, network payloads, commands, and translation keys
 * @param category the section of the settings screen the feature is listed in
 * @param kind     where the feature applies and who decides which version it follows
 * @param versions the versions whose behavior the feature can reproduce, in release order, ending with
 *                 {@link GameVersion#CURRENT}
 * @param likeCurrent the versions whose presets leave the feature at the current release, either because they behaved like
 *                 it although a newer version that is offered did not, or because they only had the behavior they offer as
 *                 an option that was off by default
 */
public record Feature(String id, Category category, Kind kind, List<GameVersion> versions, Set<GameVersion> likeCurrent) {
	public Feature {
		versions = List.copyOf(versions);
		likeCurrent = Set.copyOf(likeCurrent);
		if (versions.isEmpty() || versions.getLast() != GameVersion.CURRENT) {
			throw new IllegalArgumentException("Feature " + id + " must end with the current version: " + versions);
		}
	}

	/** A feature whose versions each behave like the next newer one it offers; see {@link #behaviorOf}. */
	public Feature(final String id, final Category category, final Kind kind, final List<GameVersion> versions) {
		this(id, category, kind, versions, Set.of());
	}

	/** A feature with the two versions the first releases offer: 1.8.9 and the current release. */
	static Feature of(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, List.of(GameVersion.V1_8_9, GameVersion.CURRENT));
	}

	/**
	 * A feature with an older version and the current release, for a behavior that changed before 1.8.9: 1.8.9 behaves
	 * like the current release, so the 1.8.9 preset leaves the feature at the current release (see {@link #behaviorOf}).
	 */
	static Feature of(final String id, final Category category, final Kind kind, final GameVersion older) {
		return new Feature(id, category, kind, List.of(older, GameVersion.CURRENT));
	}

	/** A feature that changed between 1.7.10 and 1.8.9 and again since, so that all three versions differ. */
	static Feature ofAll(final String id, final Category category, final Kind kind) {
		return new Feature(id, category, kind, List.of(GameVersion.V1_7_10, GameVersion.V1_8_9, GameVersion.CURRENT));
	}

	/**
	 * This feature, for a behavior that came after {@code version} and is gone again, or that {@code version} only had as
	 * an option that was off by default: presets leave the feature at the current release for {@code version}.
	 */
	Feature likeCurrentIn(final GameVersion version) {
		return new Feature(this.id, this.category, this.kind, this.versions, Set.of(version));
	}

	/**
	 * The version to choose to get how {@code version} behaved: the version itself if the feature offers it, and
	 * otherwise the next newer one it offers, because a version is only offered where the behavior changed after it.
	 */
	public GameVersion behaviorOf(final GameVersion version) {
		if (this.likeCurrent.contains(version)) {
			return GameVersion.CURRENT;
		}
		return this.versions.stream().filter(offered -> offered.compareTo(version) >= 0).findFirst().orElse(GameVersion.CURRENT);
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
