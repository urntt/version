package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.configure;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.SwingScenarios.ClickSwing;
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
 * to other players: after using items and entities and after dropping items, in both versions, and after clicks during an
 * item's use, with and without the setting that swings for them.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionSwingGameTest implements FabricClientGameTest {
	/** A swing that is drawn and that the server knows, one the server knows but the client does not draw, and so on. */
	private static final Swing SHOWN = new Swing(true, true);
	private static final Swing HIDDEN = new Swing(false, true);
	private static final Swing ONLY_DRAWN = new Swing(true, false);
	private static final Swing NONE = new Swing(false, false);
	private static final String SHIELD = "minecraft:shield";
	/** The least turn of the item, in radians, that shows a swing. */
	private static final double SEEN_TURN = 0.3;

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
			checkClicks(context, server, spot);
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

	/** A click during a use never reaches the server or the husk; the setting only draws the swing. */
	private static void checkClicks(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		setVersion(context, Features.SWING_WHILE_USING, GameVersion.V1_7_10);
		ClickSwing off = SwingScenarios.clickWhileUsing(context, server, spot, SHIELD);
		configure(context, config -> config.setSwingOnClicks(true));
		ClickSwing shield = SwingScenarios.clickWhileUsing(context, server, spot, SHIELD);
		ClickSwing apple = SwingScenarios.clickWhileUsing(context, server, spot, "minecraft:golden_apple");
		ClickSwing spyglass = SwingScenarios.clickWhileUsing(context, server, spot, SwingScenarios.SPYGLASS);
		setVersion(context, Features.SWING_WHILE_USING, GameVersion.CURRENT);
		ClickSwing still = SwingScenarios.clickWhileUsing(context, server, spot, SHIELD);
		configure(context, config -> config.setSwingOnClicks(false));
		LOGGER.info("A click during a use: with a shield and without swings on clicks {}; with them, a shield {}, a golden "
				+ "apple {}, a spyglass {}, and a shield whose pose stays still {}", off, shield, apple, spyglass, still);
		check(off.swing().equals(NONE), "a click while blocking should do nothing by itself, but " + off);
		check(shield.swing().equals(ONLY_DRAWN) && shield.turn() > SEEN_TURN, "with swings on clicks, a click while blocking "
				+ "should swing the shield, without telling the server, but " + shield);
		check(apple.swing().equals(ONLY_DRAWN) && apple.turn() > SEEN_TURN, "with swings on clicks, a click while eating should "
				+ "swing the apple, without telling the server, but " + apple);
		check(spyglass.swing().equals(NONE), "a click while looking through a spyglass should do nothing, but " + spyglass);
		check(still.swing().equals(NONE), "a click should not swing the arm where the pose stays still, but " + still);
		for (ClickSwing click : new ClickSwing[] {off, shield, apple, spyglass, still}) {
			check(click.stillUsing() && click.damage() == 0.0F, "a click during a use should neither stop it nor hit the husk, "
					+ "but " + click);
		}
	}
}
