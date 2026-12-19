package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Movement features the client alone simulates, for the local player only. Every other entity, and the local player
 * with the current version, stays vanilla.
 *
 * <ul>
 *   <li>{@link Features#VELOCITY_CUTOFF}: at the start of {@code aiStep}, vanilla sets a player's horizontal velocity
 *       to zero when its length is below 0.003, and the vertical velocity below 0.003. 1.8.9 set each axis to zero on
 *       its own below 0.005 ({@code LivingEntity.tickMovement}). The one call in {@code aiStep} that writes the cut
 *       velocity back writes 1.8.9's result, computed from the velocity before the cut.</li>
 *   <li>{@link Features#MOVEMENT_BLOCK}: on the ground, {@code travelInAir} takes the friction of the block that
 *       supports the box. 1.8.9 took the block under the player's center, one below the box's bottom.</li>
 *   <li>{@link Features#LADDER_JUMP}: vanilla climbs when the player is pushed into a ladder or jumps. 1.8.9 only
 *       climbed when pushed into it.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** 1.8.9's cutoff, per axis, in blocks per tick. */
	private static final double CUTOFF_1_8_9 = 0.005;

	@WrapOperation(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(DDD)V"))
	private void version$cutSmallVelocity(final LivingEntity entity, final double x, final double y, final double z,
			final Operation<Void> original) {
		if (this.version$isLocalPlayerOn(Features.VELOCITY_CUTOFF)) {
			Vec3 velocity = entity.getDeltaMovement();
			original.call(entity, cut(velocity.x), cut(velocity.y), cut(velocity.z));
			return;
		}
		original.call(entity, x, y, z);
	}

	@WrapOperation(method = "travelInAir",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getBlockPosBelowThatAffectsMyMovement()Lnet/minecraft/core/BlockPos;"))
	private BlockPos version$frictionBlock(final LivingEntity entity, final Operation<BlockPos> original) {
		if (this.version$isLocalPlayerOn(Features.MOVEMENT_BLOCK)) {
			return new BlockPos(Mth.floor(entity.getX()), Mth.floor(entity.getBoundingBox().minY) - 1, Mth.floor(entity.getZ()));
		}
		return original.call(entity);
	}

	@ModifyExpressionValue(method = "handleRelativeFrictionAndCalculateMovement",
			at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/LivingEntity;jumping:Z"))
	private boolean version$climbByJumping(final boolean jumping) {
		return jumping && !this.version$isLocalPlayerOn(Features.LADDER_JUMP);
	}

	private boolean version$isLocalPlayerOn(final com.urntt.version.feature.Feature feature) {
		return (Object) this instanceof LocalPlayer && VersionRules.clientIs(feature, GameVersion.V1_8_9);
	}

	private static double cut(final double velocity) {
		return Math.abs(velocity) < CUTOFF_1_8_9 ? 0.0 : velocity;
	}
}
