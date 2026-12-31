package com.urntt.version.mixin.potion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.potion.OlderPotions;
import it.unimi.dsi.fastutil.ints.Int2IntFunction;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SPLASH_POTIONS}: vanilla measures between the box of the bottle where it breaks and those around it. In 1.8.9
 * ({@code PotionEntity.onCollision}), what counted was how far the feet were from where the bottle was before its last move,
 * whoever it hit got all of it, and only three quarters of the time were left.
 */
@Mixin(ThrownSplashPotion.class)
public abstract class ThrownSplashPotionMixin {
	@WrapOperation(method = "onHitAsPotion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"))
	private AABB version$reach(final AABB box, final double x, final double y, final double z, final Operation<AABB> original) {
		ThrownSplashPotion self = (ThrownSplashPotion) (Object) this;
		return original.call(this.version$isOlder() ? self.getBoundingBox().move(self.oldPosition().subtract(self.position())) : box, x, y, z);
	}

	@WrapOperation(method = "onHitAsPotion", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/phys/AABB;distanceToSqr(Lnet/minecraft/world/phys/AABB;)D"))
	private double version$distance(final AABB box, final AABB target, final Operation<Double> original, @Local final LivingEntity entity,
			@Local(argsOnly = true) final HitResult hit) {
		if (!this.version$isOlder()) {
			return original.call(box, target);
		}
		boolean isHit = hit instanceof EntityHitResult entityHit && entityHit.getEntity() == entity;
		return isHit ? 0.0 : entity.distanceToSqr(((ThrownSplashPotion) (Object) this).oldPosition());
	}

	@WrapOperation(method = "onHitAsPotion", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffectInstance;mapDuration(Lit/unimi/dsi/fastutil/ints/Int2IntFunction;)I"))
	private int version$time(final MobEffectInstance effect, final Int2IntFunction time, final Operation<Integer> original) {
		return original.call(effect, this.version$isOlder() ? (Int2IntFunction) whole -> time.applyAsInt(OlderPotions.splashTime(whole)) : time);
	}

	@Unique
	private boolean version$isOlder() {
		return VersionRules.is(Features.SPLASH_POTIONS, GameVersion.V1_8_9, (ThrownSplashPotion) (Object) this);
	}
}
