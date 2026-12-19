package com.urntt.version.client.config;

import java.util.List;

/**
 * Where the movement, timing, and server-rule features may be active on servers without this mod, and what a reset
 * of the main toggle restores.
 *
 * @param singleplayerDefault the main toggle a reset restores in singleplayer worlds
 * @param multiplayerDefault  the main toggle a reset restores on multiplayer servers
 * @param resetOnWorldExit    whether every world starts from its default state
 * @param resetOnGameExit     whether the first world after starting the game starts from its default state
 * @param multiplayerMode     on which servers without this mod those features may be active
 * @param servers             the server list used by the whitelist and blacklist modes
 */
public record SceneRules(
		boolean singleplayerDefault,
		boolean multiplayerDefault,
		boolean resetOnWorldExit,
		boolean resetOnGameExit,
		MultiplayerMode multiplayerMode,
		List<String> servers) {
	/**
	 * The defaults: the main toggle starts on everywhere, because every feature starts on the current release;
	 * nothing is reset; and every server without the mod is ruled out.
	 */
	public static final SceneRules DEFAULTS = new SceneRules(true, true, false, false, MultiplayerMode.DISABLED, List.of());

	public SceneRules {
		servers = List.copyOf(servers);
	}
}
