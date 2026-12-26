package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#WATER_DESCEND}: in water, vanilla takes 0.04 from the player's vertical speed in each tick in which the
 * sneak key is held. 1.8.9 did not ({@code ClientPlayerEntity.tickMovement}).
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerWaterMixin {
	@WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;goDownInWater()V"))
	private boolean version$pullDown(final LocalPlayer self) {
		return !VersionRules.clientIs(Features.WATER_DESCEND, GameVersion.V1_8_9);
	}
}
