package com.urntt.version.client.compat;

import com.urntt.version.VersionMod;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Connects the mod to its optional OneConfig integration without referencing OneConfig classes. The integration in
 * {@code compat.oneconfig} registers itself here when OneConfig calls its entrypoint, so while OneConfig is not
 * installed nothing is registered and OneConfig mode is unavailable.
 */
public final class OneConfigBridge {
	/** OneConfig's mod id. */
	public static final String MOD_ID = "oneconfig";

	/**
	 * Name of the file OneConfig keeps this mod's settings in. OneConfig keeps its files in the same config directory
	 * as the mod's own {@code version.json} and watches them for changes, so its file needs a name of its own.
	 */
	public static final String CONFIG_FILE_NAME = VersionMod.MOD_ID + "-oneconfig.json";

	/*
	 * Ids of the settings' properties in OneConfig's config tree, also their keys in OneConfig's file. The integration
	 * builds the tree from the feature registry with these ids.
	 */

	/** The main toggle, also the switch on the mod's card in OneConfig's mod list. */
	public static final String ENABLED_PROPERTY = "enabled";
	/** The button that opens the screen about the textures of 1.8.9. */
	public static final String LEGACY_TEXTURES_PROPERTY = "legacy_textures";

	/** Whether clicks during an item's use swing the arm. */
	public static final String SWING_ON_CLICKS_PROPERTY = "swing_on_clicks";

	private static final String FOLLOW_SERVER_SUFFIX = "_follow_server";
	private static final String PRESET_PREFIX = "preset_";
	private static final String SUGGESTED_PREFIX = "suggested_";

	private static @Nullable Supplier<EditableSettings> settings;
	private static @Nullable Runnable openOneConfig;
	private static Runnable changeListener = () -> {
	};

	private OneConfigBridge() {
	}

	/** The property holding a feature's version, by the version's id. */
	public static String versionProperty(final Feature feature) {
		return feature.id();
	}

	/** The property holding whether a feature follows the server's suggestion. */
	public static String followServerProperty(final Feature feature) {
		return feature.id() + FOLLOW_SERVER_SUFFIX;
	}

	/** The group that holds the version and "follow server" properties of a category's features that servers suggest. */
	public static String suggestedGroup(final Category category) {
		return SUGGESTED_PREFIX + category.name().toLowerCase(Locale.ROOT);
	}

	/** The button that applies the preset for {@code version}. */
	public static String presetProperty(final GameVersion version) {
		return PRESET_PREFIX + version.name().toLowerCase(Locale.ROOT);
	}

	/**
	 * Called by the OneConfig integration once its settings are registered with OneConfig.
	 *
	 * @param settings the settings OneConfig holds
	 * @param openOneConfig opens OneConfig's screen on this mod's page
	 */
	public static void register(final Supplier<EditableSettings> settings, final Runnable openOneConfig) {
		OneConfigBridge.settings = settings;
		OneConfigBridge.openOneConfig = openOneConfig;
	}

	/** Whether OneConfig is installed and holds this mod's settings. */
	public static boolean isAvailable() {
		return settings != null;
	}

	/** The settings OneConfig holds, if it is available. */
	public static Optional<EditableSettings> settings() {
		return settings != null ? Optional.of(settings.get()) : Optional.empty();
	}

	/** Opens OneConfig's screen on this mod's page, if OneConfig is available. */
	public static void openOneConfig() {
		if (openOneConfig != null) {
			openOneConfig.run();
		}
	}

	/** Sets what runs after OneConfig's settings change, wherever they were changed. */
	public static void setChangeListener(final Runnable listener) {
		changeListener = listener;
	}

	/** Called by the OneConfig integration after one of its settings changed. */
	public static void changed() {
		changeListener.run();
	}
}
