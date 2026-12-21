package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

/**
 * Measures the HUD and screen features in a singleplayer world, each in both of its versions, through the sprites the
 * HUD and the inventory draw, the inventory's widgets, and where it places its image.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionHudGameTest implements FabricClientGameTest {
	private static final String SPEED_ICON = "mob_effect/speed";
	private static final String OFFHAND_SLOT = "hud/hotbar_offhand_";
	private static final String EFFECT_BACKGROUND = "container/inventory/effect_background";
	/** A screen width with less than the 32 pixels the current list needs right of the inventory. */
	private static final int NARROW_WIDTH = 213;
	/** The survival inventory's width. */
	private static final int INVENTORY_WIDTH = 176;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			TestSupport.feet(context);

			checkHudEffects(context, server);
			checkOffhandSlot(context, server);
			checkRecipeBook(context);
			checkInventoryEffects(context, server);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkHudEffects(final ClientGameTestContext context, final TestServerContext server) {
		HudScenarios.giveSpeed(context, server);
		List<SpriteRecorder.Sprite> current = HudScenarios.drawn(context, SPEED_ICON);
		setVersion(context, Features.HUD_EFFECTS, GameVersion.V1_8_9);
		List<SpriteRecorder.Sprite> old = HudScenarios.drawn(context, SPEED_ICON);
		setVersion(context, Features.HUD_EFFECTS, GameVersion.CURRENT);
		HudScenarios.clearEffects(context, server);
		LOGGER.info("Speed's icon on the HUD, current and 1.8.9: {} and {}", current, old);
		check(current.size() == 1, "with the current HUD Speed's icon should be drawn once, but " + current);
		check(old.isEmpty(), "with 1.8.9's HUD no effect icon should be drawn, but " + old);
	}

	private static void checkOffhandSlot(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("item replace entity @p weapon.offhand with minecraft:stick");
		context.waitFor(client -> !client.player.getOffhandItem().isEmpty());
		List<SpriteRecorder.Sprite> current = HudScenarios.drawnStartingWith(context, OFFHAND_SLOT);
		setVersion(context, Features.OFFHAND_SLOT, GameVersion.V1_8_9);
		List<SpriteRecorder.Sprite> old = HudScenarios.drawnStartingWith(context, OFFHAND_SLOT);
		boolean stillHeld = context.computeOnClient(client -> !client.player.getOffhandItem().isEmpty());
		setVersion(context, Features.OFFHAND_SLOT, GameVersion.CURRENT);
		server.runCommand("item replace entity @p weapon.offhand with minecraft:air");
		LOGGER.info("The offhand's slot next to the hotbar, current and 1.8.9: {} and {}", current, old);
		check(current.size() == 1, "with the current hotbar the offhand's slot should be drawn, but " + current);
		check(old.isEmpty() && stillHeld, "with 1.8.9's hotbar the offhand's slot should not be drawn while the offhand "
				+ "still holds its item, but " + old);
	}

	private static void checkRecipeBook(final ClientGameTestContext context) {
		HudScenarios.openInventory(context);
		boolean currentButton = HudScenarios.hasRecipeBookButton(context);
		int width = HudScenarios.screenWidth(context);
		int closed = HudScenarios.leftPos(context);
		// Open the book, which the game saves, and see that 1.8.9's version keeps it hidden all the same.
		HudScenarios.clickRecipeBookButton(context);
		int open = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.RECIPE_BOOK, GameVersion.V1_8_9);
		HudScenarios.openInventory(context);
		boolean oldButton = HudScenarios.hasRecipeBookButton(context);
		int old = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.RECIPE_BOOK, GameVersion.CURRENT);
		HudScenarios.openInventory(context);
		int reopened = HudScenarios.leftPos(context);
		HudScenarios.clickRecipeBookButton(context);
		HudScenarios.closeScreen(context);
		LOGGER.info("The inventory's recipe book button and left edge, current with the book closed, open, and open again "
				+ "after 1.8.9: {}, {}, {}, and {}; 1.8.9 with the book left open: {} and {}", currentButton, closed, open,
				reopened, oldButton, old);
		int middle = (width - INVENTORY_WIDTH) / 2;
		check(currentButton && closed == middle, "the current inventory should have the recipe book button and be in the "
				+ "middle, but " + currentButton + " at " + closed);
		check(open == 177 + (width - INVENTORY_WIDTH - 200) / 2 && reopened == open, "the current inventory should move "
				+ "beside the open recipe book, and the book stay open, but it was at " + open + " and " + reopened);
		check(!oldButton && old == middle, "1.8.9's inventory should have no recipe book button and stay in the middle with "
				+ "the book left open, but " + oldButton + " at " + old);
	}

	private static void checkInventoryEffects(final ClientGameTestContext context, final TestServerContext server) {
		HudScenarios.giveSpeed(context, server);
		HudScenarios.openInventory(context);
		int width = HudScenarios.screenWidth(context);
		int current = HudScenarios.leftPos(context);
		List<SpriteRecorder.Sprite> currentBoxes = HudScenarios.drawn(context, EFFECT_BACKGROUND);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.INVENTORY_EFFECTS, GameVersion.V1_8_9);
		HudScenarios.openInventory(context);
		int old = HudScenarios.leftPos(context);
		List<SpriteRecorder.Sprite> oldBoxes = HudScenarios.drawn(context, EFFECT_BACKGROUND);
		boolean oldHudIcons = !HudScenarios.drawn(context, SPEED_ICON).stream()
				.filter(sprite -> sprite.y() < 10 && sprite.x() > width - 30).toList().isEmpty();
		// 1.8.9 places the inventory again every tick, so it moves back once the effect ends.
		HudScenarios.clearEffects(context, server);
		context.waitTicks(2);
		int afterEffect = HudScenarios.leftPos(context);
		HudScenarios.giveSpeed(context, server);
		context.waitTicks(2);
		int withEffectAgain = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		boolean oldNarrow = HudScenarios.showsEffectsWhenNarrow(context, NARROW_WIDTH);
		setVersion(context, Features.INVENTORY_EFFECTS, GameVersion.CURRENT);
		boolean currentNarrow = HudScenarios.showsEffectsWhenNarrow(context, NARROW_WIDTH);
		HudScenarios.clearEffects(context, server);
		LOGGER.info("The inventory's left edge and its effect boxes with Speed, current: {} and {}; 1.8.9: {} and {}, then {} "
				+ "once the effect ended and {} with it again", current, currentBoxes, old, oldBoxes, afterEffect,
				withEffectAgain);
		int middle = (width - INVENTORY_WIDTH) / 2;
		int beside = 160 + (width - INVENTORY_WIDTH - 200) / 2;
		check(current == middle && currentBoxes.size() == 1 && currentBoxes.getFirst().x() == middle + INVENTORY_WIDTH + 2,
				"the current inventory should stay in the middle with its effect on its right, but it is at " + current
						+ " with " + currentBoxes);
		check(old == beside && oldBoxes.size() == 1 && oldBoxes.getFirst().x() == beside - 124
				&& oldBoxes.getFirst().width() == 140, "1.8.9's inventory should move right with its effect in a box 140 "
						+ "wide on its left, but it is at " + old + " with " + oldBoxes);
		check(!oldHudIcons, "while 1.8.9's inventory lists the effects, the HUD should not draw their icons");
		LOGGER.info("Whether an inventory {} wide shows its effects, current and 1.8.9: {} and {}", NARROW_WIDTH, currentNarrow,
				oldNarrow);
		check(!currentNarrow && oldNarrow, "on a narrow screen only 1.8.9's inventory should show its effects, on its left, "
				+ "but the current one does: " + currentNarrow + ", and 1.8.9's: " + oldNarrow);
		check(afterEffect == middle && withEffectAgain == beside, "1.8.9's inventory should move as effects end and begin, "
				+ "but it was at " + afterEffect + " and " + withEffectAgain);
	}
}
