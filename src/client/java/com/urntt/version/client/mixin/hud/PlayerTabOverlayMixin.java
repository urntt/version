package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyTabList;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** {@link Features#TAB_LIST}: draws 1.7.10's player list instead of the current one ({@link LegacyTabList}). */
@Mixin(PlayerTabOverlay.class)
public abstract class PlayerTabOverlayMixin {
	@Shadow
	public abstract Component getNameForDisplay(PlayerInfo info);

	@Shadow
	protected abstract void extractPingIcon(GuiGraphicsExtractor graphics, int slotWidth, int xo, int yo, PlayerInfo info);

	@WrapMethod(method = "extractContents")
	private void version$legacyList(final GuiGraphicsExtractor graphics, final int screenWidth, final Scoreboard scoreboard,
			final @Nullable Objective objective, final Operation<Void> original) {
		if (VersionRules.clientIs(Features.TAB_LIST, GameVersion.V1_7_10)) {
			LegacyTabList.extract(graphics, screenWidth, scoreboard, objective, this::getNameForDisplay, this::extractPingIcon);
		} else {
			original.call(graphics, screenWidth, scoreboard, objective);
		}
	}
}
