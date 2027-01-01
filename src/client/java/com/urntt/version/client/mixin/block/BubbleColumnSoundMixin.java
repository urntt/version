package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.BubbleColumnAmbientSoundHandler;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BUBBLE_COLUMNS}: the sound of getting into one. */
@Mixin(BubbleColumnAmbientSoundHandler.class)
public abstract class BubbleColumnSoundMixin {
	@WrapOperation(method = "tick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;playSound(Lnet/minecraft/sounds/SoundEvent;FF)V"))
	private void version$enterColumn(final LocalPlayer player, final SoundEvent sound, final float volume, final float pitch,
			final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.BUBBLE_COLUMNS, GameVersion.V1_8_9)) {
			original.call(player, sound, volume, pitch);
		}
	}
}
