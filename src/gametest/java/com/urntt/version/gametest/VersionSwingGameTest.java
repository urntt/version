package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.SwingScenarios.DropSwings;
import com.urntt.version.gametest.SwingScenarios.Swing;
import com.urntt.version.gametest.SwingScenarios.UseSwings;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;

/**
 * Checks in a singleplayer world when the player's arm swings, on the client's screen and on the server, which shows it
 * to other players: after using items and entities and after dropping items, in both versions.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionSwingGameTest implements FabricClientGameTest {
	/** A swing that is drawn and that the server knows, and one the server knows but the client does not draw. */
	private static final Swing SHOWN = new Swing(true, true);
	private static final Swing HIDDEN = new Swing(false, true);

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos spot = TestSupport.feet(context).offset(0, 0, 4);
			checkUses(context, server, spot);
			checkDrops(context, server, spot);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkUses(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		UseSwings current = SwingScenarios.useSwings(context, server, spot);
		setVersion(context, Features.USE_SWING, GameVersion.V1_8_9);
		UseSwings old = SwingScenarios.useSwings(context, server, spot);
		setVersion(context, Features.USE_SWING, GameVersion.CURRENT);
		LOGGER.info("Swings after uses, current: {}", current);
		LOGGER.info("Swings after uses, 1.8.9: {}", old);
		check(current.equals(new UseSwings(SHOWN, SHOWN, SHOWN, SHOWN, SHOWN, SHOWN, SHOWN, SHOWN)),
				"the arm should swing after every use now, but " + current);
		check(old.equals(new UseSwings(HIDDEN, SHOWN, SHOWN, HIDDEN, HIDDEN, SHOWN, SHOWN, SHOWN)), "in 1.8.9 the arm should "
				+ "only swing for the fishing rod, the creeper, and the blocks, with the server told as now, but " + old);
	}

	private static void checkDrops(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		DropSwings current = SwingScenarios.dropSwings(context, server, spot);
		setVersion(context, Features.DROP_SWING, GameVersion.V1_8_9);
		DropSwings old = SwingScenarios.dropSwings(context, server, spot);
		setVersion(context, Features.DROP_SWING, GameVersion.CURRENT);
		LOGGER.info("Swings after dropping items with the key and out of a slot, current and 1.8.9: {} and {}", current, old);
		check(current.equals(new DropSwings(SHOWN, SHOWN)), "the arm should swing after dropping an item now, but " + current);
		check(old.equals(new DropSwings(HIDDEN, HIDDEN)), "in 1.8.9 the arm should not swing after dropping an item, but " + old);
	}
}
