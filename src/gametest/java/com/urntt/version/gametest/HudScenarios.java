package com.urntt.version.gametest;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.urntt.version.client.mixin.hud.ContainerScreenAccessor;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.phys.Vec3;

/** Scenarios for the HUD and screen features: what is drawn in a few frames, and where the inventory is placed. */
@SuppressWarnings("UnstableApiUsage")
final class HudScenarios {
	/** Ticks to draw a few frames with the current settings. */
	private static final int DRAW_TICKS = 3;
	private static final int NARROW_HEIGHT = 240;
	private static final String CROSSHAIR_INDICATOR = "hud/crosshair_attack_indicator_";
	private static final String HOTBAR_INDICATOR = "hud/hotbar_attack_indicator_";
	/** Longer than an iron sword or spear takes to recover its attack strength. */
	private static final int ATTACK_RECOVERY_TICKS = 30;
	/** How close the client's air must come to the server's: it can change by a few ticks' worth meanwhile. */
	private static final int AIR_SYNC_MARGIN = 10;

	private HudScenarios() {
	}

	/** The sprites with {@code path} drawn in the next few frames. */
	static List<SpriteRecorder.Sprite> drawn(final ClientGameTestContext context, final String path) {
		SpriteRecorder.clear();
		context.waitTicks(DRAW_TICKS);
		return SpriteRecorder.drawn(path);
	}

	/** The sprites whose path starts with {@code prefix} drawn in the next few frames. */
	static List<SpriteRecorder.Sprite> drawnStartingWith(final ClientGameTestContext context, final String prefix) {
		SpriteRecorder.clear();
		context.waitTicks(DRAW_TICKS);
		return SpriteRecorder.drawnStartingWith(prefix);
	}

	/**
	 * What is drawn of the attack indicator, placed as {@code status} chooses, in the next few frames after a hit, with
	 * {@code item} in the main hand.
	 */
	static List<SpriteRecorder.Sprite> attackIndicator(final ClientGameTestContext context, final TestServerContext server,
			final Item item, final AttackIndicatorStatus status) {
		server.runCommand("item replace entity @p weapon.mainhand with " + BuiltInRegistries.ITEM.getKey(item));
		context.waitFor(client -> client.player.getMainHandItem().is(item));
		context.runOnClient(client -> client.options.attackIndicator().set(status));
		// Holding another item restarts the attack strength as well, so let it recover before the hit.
		context.waitTicks(ATTACK_RECOVERY_TICKS);
		context.runOnClient(client -> client.player.resetAttackStrengthTicker());
		return drawnStartingWith(context, status == AttackIndicatorStatus.HOTBAR ? HOTBAR_INDICATOR : CROSSHAIR_INDICATOR);
	}

	static void giveSpeed(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("effect give @a minecraft:speed 600 0");
		context.waitFor(client -> !client.player.getActiveEffects().isEmpty());
	}

	static void clearEffects(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("effect clear @a");
		context.waitFor(client -> client.player.getActiveEffects().isEmpty());
	}

	/** Opens the survival inventory and waits for it to be drawn. */
	static void openInventory(final ClientGameTestContext context) {
		context.setScreen(() -> new InventoryScreen(context.computeOnClient(client -> client.player)));
		context.waitFor(client -> client.gui.screen() instanceof InventoryScreen);
		context.waitTicks(DRAW_TICKS);
	}

	static void closeScreen(final ClientGameTestContext context) {
		context.setScreen(() -> null);
		context.waitTicks(1);
	}

	/** Where the open inventory's image starts, in the GUI's scaled pixels. */
	static int leftPos(final ClientGameTestContext context) {
		return context.computeOnClient(client -> ((ContainerScreenAccessor) client.gui.screen()).version$getLeftPos());
	}

	/** The screen's width, in the GUI's scaled pixels. */
	static int screenWidth(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen().width);
	}

	/** Whether the open screen has an image button: in the inventory, only the recipe book's. */
	static boolean hasRecipeBookButton(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.gui.screen().children().stream()
				.anyMatch(child -> child instanceof ImageButton));
	}

	/** Clicks the open screen's recipe book button with the real mouse, which opens or closes the book. */
	static void clickRecipeBookButton(final ClientGameTestContext context) {
		double[] position = context.computeOnClient(client -> {
			ImageButton button = client.gui.screen().children().stream().filter(child -> child instanceof ImageButton)
					.map(ImageButton.class::cast).findFirst().orElseThrow(() -> new AssertionError("no recipe book button"));
			Window window = client.getWindow();
			double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
			return new double[] {(button.getX() + button.getWidth() / 2.0) * scale, (button.getY() + button.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(position[0], position[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(DRAW_TICKS);
		context.getInput().setCursorPos(0, 0);
	}

	/**
	 * Whether a survival inventory laid out on a screen {@code width} wide, too narrow for the current list on its right,
	 * counts as showing the effects, which keeps the HUD from drawing their icons.
	 */
	static boolean showsEffectsWhenNarrow(final ClientGameTestContext context, final int width) {
		return context.computeOnClient(client -> {
			InventoryScreen screen = new InventoryScreen(client.player);
			screen.init(width, NARROW_HEIGHT);
			return screen.showsActiveEffects();
		});
	}

	/**
	 * A column of water three blocks deep in glass east of {@code base}, with the player at its bottom and their air set
	 * to {@code air}, waiting until the client has it.
	 */
	static void underwater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int air) {
		BlockPos column = base.offset(6, 0, -6);
		TestSupport.fill(server, column.offset(-1, -1, -1), column.offset(1, 3, 1), "minecraft:glass");
		TestSupport.fill(server, column, column.above(2), "minecraft:water");
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(column), 0.0F);
		setAir(context, server, air);
		context.waitFor(client -> client.player.isUnderWater());
	}

	/** Takes the player out of the water to {@code base}, with their air set to {@code air}, and removes the column. */
	static void outOfWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int air) {
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base), 0.0F);
		BlockPos column = base.offset(6, 0, -6);
		TestSupport.fill(server, column.offset(-1, -1, -1), column.offset(1, 3, 1), "minecraft:air");
		setAir(context, server, air);
	}

	private static void setAir(final ClientGameTestContext context, final TestServerContext server, final int air) {
		server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().setAirSupply(air));
		context.waitFor(client -> Math.abs(client.player.getAirSupply() - air) < AIR_SYNC_MARGIN);
	}

	/** The rectangles drawn for the first hotbar slot's durability bar in the next few frames. */
	static List<FillRecorder.Fill> hotbarBar(final ClientGameTestContext context) {
		int[] start = context.computeOnClient(client -> new int[] {
			client.getWindow().getGuiScaledWidth() / 2 - 90 + 2 + 2, client.getWindow().getGuiScaledHeight() - 16 - 3 + 13});
		FillRecorder.clear();
		context.waitTicks(DRAW_TICKS);
		return FillRecorder.at(start[0], start[1]);
	}

	/** The tooltip lines of {@code stack}, as the client builds them for the player. */
	static List<Component> tooltip(final ClientGameTestContext context, final ItemStack stack) {
		return context.computeOnClient(client -> stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player,
				TooltipFlag.NORMAL));
	}
}
