package com.urntt.version.feature;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;

/**
 * A Minecraft version whose behavior a feature can reproduce, in release order.
 *
 * <p>{@link #CURRENT} stands for the release this build of the mod runs on: its behavior is vanilla's, and it is
 * labelled with the running game's version name. Its id stays {@code current}, so saved settings and server
 * suggestions keep their meaning when the mod moves to a new release.
 */
public enum GameVersion {
	V1_7_10("1.7.10"),
	V1_8_9("1.8.9"),
	CURRENT("current");

	/** Every version, the current release first, as the presets are listed. */
	public static final List<GameVersion> NEWEST_FIRST = List.of(values()).reversed();

	private final String id;

	GameVersion(final String id) {
		this.id = id;
	}

	/** The id used in configuration files, network payloads, commands, and translation keys. */
	public String id() {
		return this.id;
	}

	/** The version's name as players know it, for example "1.8.9" or the running release's name. */
	public String displayName() {
		return this == CURRENT ? SharedConstants.getCurrentVersion().name() : this.id;
	}

	public Component label() {
		return Component.literal(this.displayName());
	}

	public static Optional<GameVersion> byId(final String id) {
		return Arrays.stream(values()).filter(version -> version.id.equals(id)).findFirst();
	}
}
