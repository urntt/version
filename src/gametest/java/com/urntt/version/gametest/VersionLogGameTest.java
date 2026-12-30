package com.urntt.version.gametest;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Runs last and fails if the mod caused a problem in any test that the game only wrote to its log. */
@SuppressWarnings("UnstableApiUsage")
public final class VersionLogGameTest implements FabricClientGameTest {
	@Override
	public void runTest(final ClientGameTestContext context) {
		List<String> problems = LogWatch.problems();
		if (!problems.isEmpty()) {
			throw new AssertionError("The log should have no problems of the mod: " + problems);
		}
	}
}
