package com.urntt.version.gametest;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Answers the server's pings in the client's place while the server is still sending them, as ViaBackwards does for old
 * clients. These have no Fabric API either, whose messages would help the server along, so such messages get lost.
 */
public final class EarlyAnswers {
	private static final AtomicInteger GIVEN = new AtomicInteger();
	private static volatile boolean enabled;

	private EarlyAnswers() {
	}

	/** Called by the test-only mixin on a network thread. */
	public static boolean isEnabled() {
		return enabled;
	}

	/** Called by the test-only mixin on a network thread, for each ping that the server sends. Returns whether it is answered here. */
	public static boolean answer() {
		if (enabled) {
			GIVEN.incrementAndGet();
		}
		return enabled;
	}

	static void enable(final boolean enable) {
		GIVEN.set(0);
		enabled = enable;
	}

	static int given() {
		return GIVEN.get();
	}
}
