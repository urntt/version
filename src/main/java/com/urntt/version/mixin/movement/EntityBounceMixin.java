package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * {@link Features#SLIME_BOUNCE}: vanilla throws back what lands on a slime block by where in the tick it landed, dropped
 * items at 0.8 of that, and nothing that falls no faster than gravity makes it within a tick. 1.8.9 turned the speed
 * around ({@code SlimeBlock.onEntityLand}), and dropped items turned it back at once ({@code ItemEntity.tick}).
 * {@link Features#BED_BOUNCE}: vanilla's beds throw back three quarters of the speed; in 1.8.9, they were like any block.
 */
@Mixin(Entity.class)
public abstract class EntityBounceMixin {
	@Shadow
	public boolean verticalCollisionBelow;

	@Shadow
	public abstract Vec3 getDeltaMovement();

	@Shadow
	public abstract boolean isSuppressingBounce();

	/** At the end of the method, when the entity still has the speed it landed with. */
	@ModifyArg(method = "restituteMovementAfterCollisions",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
	private Vec3 version$turnAround(final Vec3 movement, @Local(argsOnly = true) final BlockState landedOn) {
		Entity self = (Entity) (Object) this;
		double speed = this.getDeltaMovement().y;
		if (!this.verticalCollisionBelow || speed >= 0.0 || !landedOn.is(Blocks.SLIME_BLOCK) || this.isSuppressingBounce()
				|| !VersionRules.is(Features.SLIME_BOUNCE, GameVersion.V1_8_9, self)) {
			return movement;
		}
		return movement.with(Direction.Axis.Y, self instanceof ItemEntity ? 0.0 : -speed);
	}

	@ModifyReturnValue(method = "getBlockBounciness", at = @At("RETURN"))
	private double version$bedBounciness(final double bounciness, @Local(argsOnly = true) final Block landedOn) {
		boolean isHard = landedOn instanceof AbstractBedBlock && VersionRules.is(Features.BED_BOUNCE, GameVersion.V1_8_9, (Entity) (Object) this);
		return isHard ? 0.0 : bounciness;
	}
}
