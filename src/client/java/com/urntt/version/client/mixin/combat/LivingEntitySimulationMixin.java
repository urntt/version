package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.client.combat.LegacyMobMotion;
import com.urntt.version.feature.Features;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#MOB_MOTION}: lets {@code LivingEntity.aiStep} move a mob on the client too, as 1.7.10's
 * {@code LivingEntity.mobTick} did; see {@link LegacyMobMotion}.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySimulationMixin {
	/** The conditions of the last travel in the method; the first use of each one is about something else. */
	@ModifyExpressionValue(method = "aiStep", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;canSimulateMovement()Z", ordinal = 1),
			@At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isEffectiveAi()Z", ordinal = 1)})
	private boolean version$travelOnClient(final boolean travels) {
		return travels || LegacyMobMotion.applies((LivingEntity) (Object) this);
	}

	@WrapOperation(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;travel(Lnet/minecraft/world/phys/Vec3;)V"))
	private void version$travel(final LivingEntity entity, final Vec3 input, final Operation<Void> original) {
		if (LegacyMobMotion.applies(entity)) {
			LegacyMobMotion.simulate(entity, () -> original.call(entity, input));
		} else {
			original.call(entity, input);
		}
	}
}
