package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link com.urntt.version.feature.Features#VELOCITY_CUTOFF}: at the start of {@code aiStep}, vanilla sets a player's
 * horizontal velocity to zero when its length is below 0.003, and the vertical velocity below 0.003. 1.8.9 instead
 * set each axis to zero on its own when it was below 0.005 ({@code LivingEntity.tickMovement}).
 *
 * <p>The mixin wraps the one call in {@code aiStep} that writes the cut velocity back, and for the local player with
 * the 1.8.9 version writes 1.8.9's result, computed from the velocity before the cut. Every other entity, and the
 * local player with the current version, stays vanilla.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** 1.8.9's cutoff, per axis, in blocks per tick. */
	private static final double CUTOFF_1_8_9 = 0.005;

	@WrapOperation(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"))
	private void version$cutSmallVelocity(final LivingEntity entity, final double x, final double y, final double z,
			final Operation<Void> original) {
		if ((Object) this instanceof LocalPlayer && VersionRules.clientIs(Features.VELOCITY_CUTOFF, GameVersion.V1_8_9)) {
			Vec3 velocity = entity.getDeltaMovement();
			original.call(entity, cut(velocity.x), cut(velocity.y), cut(velocity.z));
			return;
		}
		original.call(entity, x, y, z);
	}

	private static double cut(final double velocity) {
		return Math.abs(velocity) < CUTOFF_1_8_9 ? 0.0 : velocity;
	}
}
