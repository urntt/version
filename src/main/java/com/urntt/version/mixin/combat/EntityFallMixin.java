package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.LegacyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * How far an entity falls, for {@link Features#WATER_FALL} and {@link Features#FALL_DAMAGE}. After each move, vanilla
 * adds its height to the fall distance, multiplies the fall distance by the fluids' fall distance multipliers
 * ({@code EntityFluidInteraction.getFallDistanceMultiplier}), and lands. The multipliers are those of the fluids the
 * entity is in, and 0 for water the move only passed through ({@code visitedFluidDuringMovement}, which the server also
 * traces along the move a client reports in {@code ServerPlayer.fallDamageResettingHack}).
 *
 * <p>1.8.9 left the move that lands out of the fall ({@code Entity.fall}), and cleared the fall distance before a move
 * was added to it, in water the entity was in when the tick started ({@code Entity.checkWaterState}) or when the move
 * ended ({@code LivingEntity.fall}), but not in water the move only passed through.
 */
@Mixin(Entity.class)
public abstract class EntityFallMixin {
	@ModifyVariable(method = "updateFallDistanceAndCheckFallDamage", at = @At("HEAD"), argsOnly = true)
	private double version$countFall(final double movementY, final double originalMovementY, final boolean onGround,
			final BlockState state, final BlockPos pos) {
		Entity entity = (Entity) (Object) this;
		boolean inWater = version$followsOldWater() && LegacyFluids.endsFall((Player) entity);
		if (inWater) {
			entity.resetFallDistance();
		}
		boolean leavesLandingOut = inWater
				|| entity instanceof LivingEntity && VersionRules.is(Features.FALL_DAMAGE, GameVersion.V1_8_9, entity);
		return onGround && leavesLandingOut ? 0.0 : movementY;
	}

	@WrapOperation(method = "updateFallDistanceAndCheckFallDamage",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityFluidInteraction;getFallDistanceMultiplier()F"))
	private float version$leaveOutWater(final EntityFluidInteraction fluids, final Operation<Float> original) {
		return version$followsOldWater() ? LegacyFluids.fallDistanceMultiplierWithoutWater(fluids) : original.call(fluids);
	}

	/** Players, on both sides: the server deals fall damage, and the local player keeps a fall distance of its own. */
	@Unique
	private boolean version$followsOldWater() {
		return (Object) this instanceof Player player && (player.isLocalPlayer() || !player.level().isClientSide())
				&& VersionRules.is(Features.WATER_FALL, GameVersion.V1_8_9, player);
	}
}
