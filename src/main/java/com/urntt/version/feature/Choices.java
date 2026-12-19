package com.urntt.version.feature;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * An immutable choice of version for each feature. Features without an entry follow the current release.
 */
public final class Choices {
	/** Every feature on the current release, that is, vanilla. */
	public static final Choices CURRENT = new Choices(Map.of());

	private final Map<Feature, GameVersion> versions;

	private Choices(final Map<Feature, GameVersion> versions) {
		this.versions = Map.copyOf(versions);
	}

	/** Every feature that supports {@code version} set to it, the others to the current release. */
	public static Choices preset(final GameVersion version) {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			if (feature.supports(version)) {
				versions.put(feature, version);
			}
		}
		return of(versions);
	}

	/** The given versions, leaving out those a feature does not support. */
	public static Choices of(final Map<Feature, GameVersion> versions) {
		Map<Feature, GameVersion> supported = new LinkedHashMap<>();
		versions.forEach((feature, version) -> {
			if (feature.supports(version) && version != GameVersion.CURRENT) {
				supported.put(feature, version);
			}
		});
		return supported.isEmpty() ? CURRENT : new Choices(supported);
	}

	/**
	 * Reads choices by id, as configuration files and network payloads store them. Unknown features and versions are
	 * ignored, so data from a newer or older mod version still loads.
	 */
	public static Choices fromIds(final Map<String, String> ids) {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		ids.forEach((featureId, versionId) -> {
			Optional<Feature> feature = Features.byId(featureId);
			Optional<GameVersion> version = GameVersion.byId(versionId);
			if (feature.isPresent() && version.isPresent()) {
				versions.put(feature.get(), version.get());
			}
		});
		return of(versions);
	}

	/** The choices by id, for every feature of the registry, in its order. */
	public Map<String, String> toIds() {
		Map<String, String> ids = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			ids.put(feature.id(), this.get(feature).id());
		}
		return ids;
	}

	public GameVersion get(final Feature feature) {
		return this.versions.getOrDefault(feature, GameVersion.CURRENT);
	}

	public Choices with(final Feature feature, final GameVersion version) {
		Map<Feature, GameVersion> changed = new LinkedHashMap<>(this.versions);
		changed.put(feature, version);
		return of(changed);
	}

	@Override
	public boolean equals(final Object other) {
		return other instanceof Choices choices && choices.versions.equals(this.versions);
	}

	@Override
	public int hashCode() {
		return this.versions.hashCode();
	}

	@Override
	public String toString() {
		return "Choices" + this.toIds();
	}
}
