package com.urntt.version.older;

import org.jspecify.annotations.Nullable;

/** Added to the server's connection to every player. */
public interface OlderConnection {
	/** The client of an older release at the other end, or {@code null} for all that do not have the mod's edition for them. */
	@Nullable OlderClient version$olderClient();

	void version$setOlderClient(OlderClient client);
}
