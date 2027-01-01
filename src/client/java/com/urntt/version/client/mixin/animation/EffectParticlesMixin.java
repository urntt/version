package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.LegacyEffectColors;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#EFFECT_PARTICLES} and {@link Features#POTION_COLORS}: the particles around whoever has an effect. 1.8.9 drew
 * one in half of the ticks, unless they were invisible.
 */
@Mixin(LivingEntity.class)
public abstract class EffectParticlesMixin {
	@ModifyExpressionValue(method = "tickEffects", at = @At(value = "CONSTANT", args = "intValue=4"))
	private int version$rarity(final int bound) {
		return VersionRules.clientIs(Features.EFFECT_PARTICLES, GameVersion.V1_8_9) ? 2 : bound;
	}

	@WrapOperation(method = "tickEffects", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/util/Util;getRandom(Ljava/util/List;Lnet/minecraft/util/RandomSource;)Ljava/lang/Object;"))
	private Object version$color(final List<ParticleOptions> particles, final RandomSource random, final Operation<Object> original) {
		return VersionRules.clientIs(Features.EFFECT_PARTICLES, GameVersion.V1_8_9) || VersionRules.clientIs(Features.POTION_COLORS, GameVersion.V1_8_9)
				? LegacyEffectColors.choose((LivingEntity) (Object) this, particles, random) : original.call(particles, random);
	}
}
