package com.urntt.version.mixin.movement;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.LegacyMovement;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#COLLISION_ORDER} and {@link Features#STEP_UP} for players, on both sides: the client moves the local
 * player, and the server moves the player again (with {@code MoverType.PLAYER}) to check the reported position. Every
 * other entity stays vanilla.
 *
 * <ul>
 *   <li>With 1.8.9's step-up, {@code collide} is replaced by {@link LegacyMovement#collide}, which also follows the
 *       chosen axis order.</li>
 *   <li>With only 1.8.9's axis order, vanilla's {@code collide} runs, and {@code axisStepOrder} in
 *       {@code collideWithShapes}, which both the move and vanilla's step-up use, returns Y, X, Z.</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
	@WrapMethod(method = "collide")
	private Vec3 version$collide(final Vec3 movement, final Operation<Vec3> original) {
		Entity self = (Entity) (Object) this;
		if (!(self instanceof Player)) {
			return original.call(movement);
		}
		boolean fixedOrder = VersionRules.is(Features.COLLISION_ORDER, GameVersion.V1_8_9, self);
		return switch (VersionRules.version(Features.STEP_UP, self)) {
			case V1_7_10 -> LegacyMovement.collide1710(self, movement, fixedOrder);
			case V1_8_9 -> LegacyMovement.collide(self, movement, fixedOrder);
			case CURRENT -> fixedOrder ? LegacyMovement.withFixedOrder(() -> original.call(movement)) : original.call(movement);
		};
	}

	@WrapOperation(method = "collideWithShapes",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Direction;axisStepOrder(Lnet/minecraft/world/phys/Vec3;)Lcom/google/common/collect/ImmutableList;"))
	private static ImmutableList<Direction.Axis> version$axisOrder(final Vec3 movement,
			final Operation<ImmutableList<Direction.Axis>> original) {
		return LegacyMovement.usesFixedOrder() ? LegacyMovement.FIXED_ORDER : original.call(movement);
	}
}
