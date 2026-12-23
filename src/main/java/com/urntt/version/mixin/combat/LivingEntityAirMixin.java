package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#AIR_REFILL}, which the server counts for every living entity: vanilla gives back 4 of the 300 in each
 * tick above the water, and under water too while an effect such as Water Breathing keeps the entity from drowning
 * ({@code LivingEntity.baseTick}). 1.8.9 filled it up at once above the water, and left it alone under water.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityAirMixin {
	@Unique
	private static final String INCREASE = "Lnet/minecraft/world/entity/LivingEntity;increaseAirSupply(I)I";

	@WrapOperation(method = "baseTick", at = @At(value = "INVOKE", target = INCREASE, ordinal = 0))
	private int version$refillUnderWater(final LivingEntity self, final int air, final Operation<Integer> original) {
		return this.version$refillsLikeOld() ? air : original.call(self, air);
	}

	@WrapOperation(method = "baseTick", at = @At(value = "INVOKE", target = INCREASE, ordinal = 1))
	private int version$refillAboveWater(final LivingEntity self, final int air, final Operation<Integer> original) {
		return this.version$refillsLikeOld() ? self.getMaxAirSupply() : original.call(self, air);
	}

	@Unique
	private boolean version$refillsLikeOld() {
		return VersionRules.is(Features.AIR_REFILL, GameVersion.V1_8_9, (LivingEntity) (Object) this);
	}
}
