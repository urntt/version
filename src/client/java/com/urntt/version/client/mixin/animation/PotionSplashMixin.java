package com.urntt.version.client.mixin.animation;

import com.urntt.version.client.animation.LegacyEffectColors;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.LevelEventHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#POTION_COLORS}: the splash of thrown potions, of which the server tells the mixed color. */
@Mixin(LevelEventHandler.class)
public abstract class PotionSplashMixin {
	@ModifyArg(method = "levelEvent", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/LevelEventHandler;potionSplashParticles(Lnet/minecraft/core/particles/ParticleType;Lnet/minecraft/core/BlockPos;ILnet/minecraft/util/RandomSource;)V"))
	private int version$color(final int color) {
		return LegacyEffectColors.shown(color);
	}
}
