package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.components.ChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#CHAT_POSITION}: 1.8.9 drew the chat from 28 pixels above the screen's bottom ({@code InGameHud}). */
@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
	private static final int BOTTOM_MARGIN_1_8_9 = 28;

	@ModifyExpressionValue(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
			at = @At(value = "CONSTANT", args = "intValue=40"))
	private int version$legacyBottomMargin(final int margin) {
		return VersionRules.clientIs(Features.CHAT_POSITION, GameVersion.V1_8_9) ? BOTTOM_MARGIN_1_8_9 : margin;
	}
}
