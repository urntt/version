package com.urntt.version.client.config;

import com.google.gson.annotations.SerializedName;
import net.minecraft.network.chat.Component;

/**
 * Decides on which servers without this mod the movement, timing, and server-rule features may be active. Servers it
 * rules out behave like the current release for them, whatever the settings.
 */
public enum MultiplayerMode {
	/** They are never active on servers without the mod. */
	@SerializedName("disabled")
	DISABLED("disabled"),
	/** They may be active only on servers in the server list. */
	@SerializedName("whitelist")
	WHITELIST("whitelist"),
	/** They may be active on every server except those in the server list. */
	@SerializedName("blacklist")
	BLACKLIST("blacklist");

	private final String id;

	MultiplayerMode(final String id) {
		this.id = id;
	}

	public Component label() {
		return Component.translatable(SettingKeys.MULTIPLAYER_MODE + "." + this.id);
	}

	public Component description() {
		return Component.translatable(SettingKeys.MULTIPLAYER_MODE + "." + this.id + SettingKeys.DESCRIPTION);
	}
}
