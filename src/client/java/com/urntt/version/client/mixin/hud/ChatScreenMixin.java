package com.urntt.version.client.mixin.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ChatLength;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#CHAT_LENGTH}: 1.8.9's chat ({@code ChatScreen}) took 100 characters, for messages and commands. */
@Mixin(ChatScreen.class)
public abstract class ChatScreenMixin {
	@ModifyArg(method = "init", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;setMaxLength(I)V"))
	private int version$longest(final int longest) {
		return VersionRules.clientIs(Features.CHAT_LENGTH, GameVersion.V1_8_9) ? ChatLength.LONGEST_1_8_9 : longest;
	}
}
