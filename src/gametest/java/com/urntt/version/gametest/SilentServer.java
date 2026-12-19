package com.urntt.version.gametest;

/**
 * Makes the test server behave like a server without the mod: while {@link #enabled} is set, it sends no
 * suggestions, so clients do not know that it has the mod. The dedicated test server runs in the same process as the
 * client, so a static flag reaches it.
 */
public final class SilentServer {
	public static volatile boolean enabled = false;

	private SilentServer() {
	}
}
