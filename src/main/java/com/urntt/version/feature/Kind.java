package com.urntt.version.feature;

/**
 * Where a feature applies and who decides which version it follows.
 */
public enum Kind {
	/**
	 * Only changes what the client draws or plays, or how the player's own mouse input is scaled. It always follows
	 * the player's own choice.
	 */
	DISPLAY("display"),
	/**
	 * Changes the local player's movement, input timing, or hit detection, or where the client moves other entities. On
	 * servers without the mod the multiplayer mode limits it; servers with the mod suggest a version.
	 */
	CLIENT_FEEL("client_feel"),
	/**
	 * Computed by the server. The server applies its own setting; the client's prediction follows the server's
	 * suggestion unless the player declines it.
	 */
	SERVER_RULE("server_rule");

	private final String id;

	Kind(final String id) {
		this.id = id;
	}

	public String id() {
		return this.id;
	}

	/** Whether servers with the mod suggest a version for features of this kind. */
	public boolean isSuggested() {
		return this != DISPLAY;
	}

	/** The translation key of the kind's explanation. */
	public String descriptionKey() {
		return "kind.version." + this.id;
	}
}
