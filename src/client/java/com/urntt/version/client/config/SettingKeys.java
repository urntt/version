package com.urntt.version.client.config;

/**
 * Translation keys of the settings, shared by the configuration screen and the key bindings. They are compile-time
 * constants, as the configuration design of the author's other mods requires for OneConfig's annotations.
 */
public final class SettingKeys {
	private static final String PREFIX = "options.version.";

	public static final String TITLE = PREFIX + "title";
	public static final String MODE = PREFIX + "mode";
	public static final String ONECONFIG_MISSING = MODE + ".oneconfig.missing";
	public static final String OPEN_ONECONFIG = PREFIX + "open_oneconfig";

	public static final String SECTION_PRESETS = PREFIX + "section.presets";
	public static final String PRESET = PREFIX + "preset";
	/** The title of OneConfig's preset buttons, which show the version on the button. */
	public static final String ONECONFIG_PRESET = PREFIX + "oneconfig_preset";
	/** The text of a button on OneConfig's page that opens one of the mod's screens. */
	public static final String ONECONFIG_OPEN = PREFIX + "oneconfig_open";
	/** The title of the group of features a server suggests versions for, on OneConfig's page. */
	public static final String ONECONFIG_SUGGESTED = PREFIX + "oneconfig_suggested";
	public static final String SECTION_CURRENT = PREFIX + "section.current";
	public static final String SECTION_DEFAULTS = PREFIX + "section.defaults";
	public static final String SECTION_RESET = PREFIX + "section.reset";
	public static final String SECTION_LEGACY_TEXTURES = PREFIX + "section.legacy_textures";
	public static final String SECTION_MULTIPLAYER = PREFIX + "section.multiplayer";

	public static final String ENABLED = PREFIX + "enabled";
	public static final String FOLLOW_SERVER = PREFIX + "follow_server";
	public static final String SWING_ON_CLICKS = PREFIX + "swing_on_clicks";
	public static final String SUGGESTED = PREFIX + "suggested";

	public static final String SINGLEPLAYER_DEFAULT = PREFIX + "singleplayer_default";
	public static final String MULTIPLAYER_DEFAULT = PREFIX + "multiplayer_default";
	public static final String RESET_ON_WORLD_EXIT = PREFIX + "reset_on_world_exit";
	public static final String RESET_ON_GAME_EXIT = PREFIX + "reset_on_game_exit";

	public static final String MULTIPLAYER_MODE = PREFIX + "multiplayer_mode";
	public static final String MULTIPLAYER_WARNING = MULTIPLAYER_MODE + ".warning";
	public static final String EDIT_SERVERS = PREFIX + "edit_servers";

	/** The button that opens the screen about the files of 1.8.9. */
	public static final String LEGACY_TEXTURES = PREFIX + "legacy_textures";

	/** Suffix of the key that describes a setting, shown as its tooltip. */
	public static final String DESCRIPTION = ".description";

	private SettingKeys() {
	}
}
