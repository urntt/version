package com.urntt.version.mixin.projectile;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#PROJECTILE_SPREAD} and {@link Features#SHOOTER_MOTION}: vanilla lets a projectile miss by a limited amount
 * ({@code Projectile.getMovementToShoot}) and adds the speed of whoever shoots it ({@code shootFromRotation}). 1.8.9 rolled
 * a normally distributed number, which has no limit, and added nothing ({@code ArrowEntity}, {@code ThrowableEntity}).
 */
@Mixin(Projectile.class)
public abstract class ProjectileMixin {
	/** What 1.8.9 multiplied its random number by for each point of inaccuracy. */
	@Unique
	private static final double SPREAD_1_8_9 = 0.0075F;

	@WrapOperation(method = "getMovementToShoot", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;triangle(DD)D"))
	private double version$deviate(final RandomSource random, final double mean, final double spread, final Operation<Double> original,
			@Local(argsOnly = true, ordinal = 1) final float inaccuracy) {
		return VersionRules.is(Features.PROJECTILE_SPREAD, GameVersion.V1_8_9, (Projectile) (Object) this)
				? random.nextGaussian() * SPREAD_1_8_9 * inaccuracy : original.call(random, mean, spread);
	}

	@WrapOperation(method = "shootFromRotation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/Entity;getKnownMovement()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 version$shooterMotion(final Entity shooter, final Operation<Vec3> original) {
		return VersionRules.is(Features.SHOOTER_MOTION, GameVersion.V1_8_9, shooter) ? Vec3.ZERO : original.call(shooter);
	}
}
