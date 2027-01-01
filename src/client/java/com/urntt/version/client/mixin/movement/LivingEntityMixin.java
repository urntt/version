package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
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
 *       climbed when pushed into it. {@link Features#TRAPDOOR_LADDER}: vanilla climbs an open trapdoor above a ladder;
 *       1.8.9 did not.</li>
 *   <li>Water ({@code travelInWater}), against 1.8.9's water branch of {@code LivingEntity.travel}:
 *       {@link Features#WATER_SINKING}: after the drag, vanilla takes a sixteenth of the gravity (none while sprinting)
 *       and 1.8.9 took 0.02, a quarter of it. {@link Features#WATER_SPRINT_DRAG}: vanilla's drag is 0.9 while
 *       sprinting; 1.8.9's was always 0.8. {@link Features#WATER_LADDER}: vanilla climbs a ladder in water; 1.8.9 only
 *       climbed out of water.</li>
 *   <li>Fluid edges: {@link Features#FLUID_JUMP}: on the ground, vanilla jumps instead of swimming up while the fluid
 *       is 0.4 blocks deep or less ({@code getFluidJumpThreshold} in {@code aiStep}); 1.8.9 swam up in any fluid it
 *       counted the player in. {@link Features#FLUID_LEDGE}: at a wall with room above, vanilla lifts the player out of
 *       a fluid only while jumping or swimming ({@code jumpOutOfFluid}); 1.8.9 always did.
 *       {@link Features#LAVA_MOVEMENT}: in lava 0.4 blocks deep or less, vanilla's vertical drag is 0.8 and it takes a
 *       sixteenth of the gravity more ({@code travelInLava}); 1.8.9 had the drag of deep lava, 0.5, everywhere.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	/** 1.8.9's cutoff, per axis, in blocks per tick. */
	private static final double CUTOFF_1_8_9 = 0.005;
	/** The share of the gravity a player sank by each tick in 1.8.9's water (0.02 of 0.08); vanilla's is a sixteenth. */
	private static final double WATER_GRAVITY_SHARE_1_8_9 = 0.25;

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

	@ModifyReturnValue(method = "trapdoorUsableAsLadder", at = @At("RETURN"))
	private boolean version$trapdoorLadder(final boolean usable) {
		return usable && !this.version$isLocalPlayerOn(Features.TRAPDOOR_LADDER);
	}

	@WrapOperation(method = "travelInWater", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;getFluidFallingAdjustedMovement(DZLnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 version$waterSinking(final LivingEntity entity, final double gravity, final boolean falling, final Vec3 movement,
			final Operation<Vec3> original) {
		if (this.version$isLocalPlayerOn(Features.WATER_SINKING)) {
			return new Vec3(movement.x, movement.y - gravity * WATER_GRAVITY_SHARE_1_8_9, movement.z);
		}
		return original.call(entity, gravity, falling, movement);
	}

	@ModifyExpressionValue(method = "travelInWater",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSprinting()Z"))
	private boolean version$waterSprintDrag(final boolean sprinting) {
		return sprinting && !this.version$isLocalPlayerOn(Features.WATER_SPRINT_DRAG);
	}

	@ModifyExpressionValue(method = "travelInWater",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onClimbable()Z"))
	private boolean version$waterLadder(final boolean climbable) {
		return climbable && !this.version$isLocalPlayerOn(Features.WATER_LADDER);
	}

	@ModifyExpressionValue(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getFluidJumpThreshold()D"))
	private double version$fluidJump(final double threshold) {
		return this.version$isLocalPlayerOn(Features.FLUID_JUMP) ? 0.0 : threshold;
	}

	@ModifyExpressionValue(method = "jumpOutOfFluid",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isJumping()Z"))
	private boolean version$fluidLedge(final boolean jumping) {
		return jumping || this.version$isLocalPlayerOn(Features.FLUID_LEDGE);
	}

	@ModifyExpressionValue(method = "travelInLava", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;isFluidDeepEnoughToSwim(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean version$lavaMovement(final boolean deep) {
		return deep || this.version$isLocalPlayerOn(Features.LAVA_MOVEMENT);
	}

	private boolean version$isLocalPlayerOn(final Feature feature) {
		return (Object) this instanceof LocalPlayer && VersionRules.clientIs(feature, GameVersion.V1_8_9);
	}

	private static double cut(final double velocity) {
		return Math.abs(velocity) < CUTOFF_1_8_9 ? 0.0 : velocity;
	}
}
