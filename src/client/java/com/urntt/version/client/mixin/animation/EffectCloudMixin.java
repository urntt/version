package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.client.animation.LegacyEffectColors;
import com.urntt.version.feature.Features;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.AreaEffectCloud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#POTION_COLORS}: the clouds of lingering potions. */
@Mixin(AreaEffectCloud.class)
public abstract class EffectCloudMixin {
	@ModifyExpressionValue(method = "clientTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/AreaEffectCloud;getParticle()Lnet/minecraft/core/particles/ParticleOptions;"))
	private ParticleOptions version$color(final ParticleOptions particle) {
		return LegacyEffectColors.shown(particle);
	}
}
