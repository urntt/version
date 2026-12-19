package com.urntt.version.feature;

/**
 * The section of the settings screen a feature is listed in.
 */
public enum Category {
	MOVEMENT("movement"),
	CAMERA("camera"),
	COMBAT_FEEL("combat_feel"),
	SERVER_RULES("server_rules"),
	BLOCKS("blocks"),
	ANIMATIONS("animations"),
	HUD("hud");

	private final String id;

	Category(final String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	public String nameKey() {
		return "category.version." + this.id;
	}
}
