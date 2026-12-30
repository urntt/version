package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.mixin.hud.ContainerScreenAccessor;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;

/**
 * Minecraft 1.8.9's list of status effects in the inventory, for {@link Features#INVENTORY_EFFECTS}. See
 * {@code docs/behavior.md}.
 *
 * <p>1.8.9's survival and creative inventories moved right while the player had effects, and listed them on their
 * left ({@code AbstractInventoryScreen}); they took the new place every tick, so they moved when an effect began or
 * ended while open.
 */
public final class LegacyInventoryEffects {
	private static final Identifier EFFECT_BACKGROUND_SPRITE = Identifier.withDefaultNamespace(
			"container/inventory/effect_background");
	/** 1.8.9 draws 140 pixels, but the last 20 of its texture are empty, so nothing covers the inventory. */
	private static final int BOX_WIDTH = 120;
	private static final int BOX_HEIGHT = 32;
	/** How far left of the inventory the list starts. */
	private static final int LIST_OFFSET = 124;
	private static final int STEP = 33;
	/** With more effects than this, they are squeezed into the space of five. */
	private static final int FULL_STEPS = 5;
	private static final int SQUEEZED_HEIGHT = 132;
	private static final int ICON_X = 6;
	private static final int ICON_Y = 7;
	private static final int ICON_SIZE = 18;
	private static final int TEXT_X = 28;
	private static final int NAME_Y = 6;
	private static final int DURATION_Y = 16;
	private static final int NAME_COLOR = 0xFFFFFFFF;
	private static final int DURATION_COLOR = 0xFF7F7F7F;
	/** 1.8.9 named the levels II, III, and IV and no others. */
	private static final int HIGHEST_NAMED_AMPLIFIER = 3;

	private LegacyInventoryEffects() {
	}

	/** Whether 1.8.9's list applies to {@code screen} now: a survival or creative inventory, while the player has effects. */
	public static boolean applies(final Screen screen) {
		Minecraft minecraft = Minecraft.getInstance();
		return (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) && minecraft.player != null
				&& !minecraft.player.getActiveEffects().isEmpty()
				&& VersionRules.clientIs(Features.INVENTORY_EFFECTS, GameVersion.V1_8_9);
	}

	/** Where 1.8.9 put the left edge of an inventory {@code imageWidth} wide beside the list, on a screen {@code width} wide. */
	public static int leftPos(final int width, final int imageWidth) {
		return 160 + (width - imageWidth - 200) / 2;
	}

	/** Draws the list left of {@code screen}'s inventory, as 1.8.9 did. */
	public static void extract(final GuiGraphicsExtractor graphics, final AbstractContainerScreen<?> screen) {
		Minecraft minecraft = Minecraft.getInstance();
		// 1.8.9 kept effects in a map by their numeric id, whose order the registry keeps.
		List<MobEffectInstance> effects = minecraft.player.getActiveEffects().stream()
				.sorted(Comparator.comparingInt(effect -> BuiltInRegistries.MOB_EFFECT.getId(effect.getEffect().value())))
				.toList();
		ContainerScreenAccessor position = (ContainerScreenAccessor) screen;
		int x = position.version$getLeftPos() - LIST_OFFSET;
		int y = position.version$getTopPos();
		int step = effects.size() > FULL_STEPS ? SQUEEZED_HEIGHT / (effects.size() - 1) : STEP;
		Font font = screen.getFont();
		float tickrate = minecraft.level.tickRateManager().tickrate();
		for (MobEffectInstance effect : effects) {
			graphics.blitSprite(GuiPipeline.TEXTURED, EFFECT_BACKGROUND_SPRITE, x, y, BOX_WIDTH, BOX_HEIGHT);
			graphics.blitSprite(GuiPipeline.TEXTURED, Hud.getMobEffectSprite(effect.getEffect()), x + ICON_X, y + ICON_Y,
					ICON_SIZE, ICON_SIZE);
			graphics.text(font, name(effect), x + TEXT_X, y + NAME_Y, NAME_COLOR);
			graphics.text(font, MobEffectUtil.formatDuration(effect, 1.0F, tickrate), x + TEXT_X, y + DURATION_Y,
					DURATION_COLOR);
			y += step;
		}
	}

	private static Component name(final MobEffectInstance effect) {
		MutableComponent name = effect.getEffect().value().getDisplayName().copy();
		int amplifier = effect.getAmplifier();
		if (amplifier >= 1 && amplifier <= HIGHEST_NAMED_AMPLIFIER) {
			name.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (amplifier + 1)));
		}
		return name;
	}
}
