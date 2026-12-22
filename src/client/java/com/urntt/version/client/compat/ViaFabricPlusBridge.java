package com.urntt.version.client.compat;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/**
 * Connects the mod to ViaFabricPlus without referencing ViaFabricPlus classes. The integration in
 * {@code compat.viafabricplus} registers itself here when ViaFabricPlus calls its entrypoint, so while ViaFabricPlus is
 * not installed nothing is registered and no server counts as an old one.
 */
public final class ViaFabricPlusBridge {
	/** ViaFabricPlus's mod id. */
	public static final String MOD_ID = "viafabricplus";

	/** What ViaFabricPlus does for the server it connects to, as the controller asks it. */
	public interface Target {
		/**
		 * The version whose behavior the server ViaFabricPlus connects to expects, when it is one of those the mod
		 * reproduces: 1.8.9 for servers of 1.8.x, and 1.7.10 for older ones. Empty for newer servers.
		 */
		Optional<GameVersion> legacyVersion();

		/** Whether ViaFabricPlus already emulates {@code feature} for the server it connects to. */
		boolean emulates(Feature feature);
	}

	/** The registered integration, or none: read it through {@link #TARGET}. */
	private static @Nullable Target registered;

	/** ViaFabricPlus's target as the controller reads it: no old server while ViaFabricPlus is not installed. */
	public static final Target TARGET = new Target() {
		@Override
		public Optional<GameVersion> legacyVersion() {
			return registered != null ? registered.legacyVersion() : Optional.empty();
		}

		@Override
		public boolean emulates(final Feature feature) {
			return registered != null && registered.emulates(feature);
		}
	};

	private ViaFabricPlusBridge() {
	}

	/** Called by the ViaFabricPlus integration when ViaFabricPlus loads it. */
	public static void register(final Target target) {
		registered = target;
	}

	/** Whether ViaFabricPlus is installed and has loaded the integration. */
	public static boolean isAvailable() {
		return registered != null;
	}
}
