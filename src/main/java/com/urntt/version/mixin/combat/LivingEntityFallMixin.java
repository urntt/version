package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#FALL_DAMAGE}, for every living entity, as the server computes it: vanilla deals the fall distance
 * less the safe fall distance (3 blocks, and one more per level of Jump Boost), plus 1.0E-6, times the damage
 * multiplier, rounded down ({@code LivingEntity.calculateFallDamage}). 1.8.9 dealt the fall distance less 3 and the
 * levels of Jump Boost, times the multiplier, rounded up ({@code LivingEntity.handleFallDamage}), so any fall past the
 * safe distance hurt. The attributes stay the current game's.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityFallMixin {
	@WrapOperation(method = "calculateFallDamage", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;floor(D)I"))
	private int version$roundFallDamageUp(final double damage, final Operation<Integer> original,
			@Local(argsOnly = true) final double fallDistance, @Local(argsOnly = true) final float damageModifier) {
		LivingEntity entity = (LivingEntity) (Object) this;
		if (!VersionRules.is(Features.FALL_DAMAGE, GameVersion.V1_8_9, entity)) {
			return original.call(damage);
		}
		double beyondSafe = fallDistance - entity.getAttributeValue(Attributes.SAFE_FALL_DISTANCE);
		return Mth.ceil(beyondSafe * damageModifier * entity.getAttributeValue(Attributes.FALL_DAMAGE_MULTIPLIER));
	}
}
