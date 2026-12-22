package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyMotion;
import com.urntt.version.feature.Features;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * {@link Features#KNOCKBACK} for the entity that is pushed, with the side's version for that entity.
 *
 * <ul>
 *   <li>The knockback of being hurt (not from an effect): vanilla scales its strength down by the knockback
 *       resistance, halves the horizontal speed, and on the ground only lifts the entity (to at most 0.4). 1.8.9
 *       ({@code LivingEntity.takeKnockback}) ignored the whole push with a chance equal to the resistance, halved the
 *       speed on every axis, and added the strength upwards, capped at 0.4, in the air too.</li>
 *   <li>The extra knockback of a hit (from an effect, such as sprinting or the Knockback enchantment): vanilla pushes
 *       the same way with that strength. 1.8.9 ({@code Entity.addVelocity}) added it to the speed without halving it
 *       or looking at the resistance, together with 0.1 upwards.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityKnockbackMixin {
	/** The older versions' highest upward speed after a knockback, and the lift of an extra knockback. */
	@Unique
	private static final double MAX_LIFT_1_8_9 = 0.4F;
	@Unique
	private static final double EXTRA_LIFT_1_8_9 = 0.1;
	/** Below this squared length, vanilla picks a random tiny direction instead. */
	@Unique
	private static final double MIN_DIRECTION_SQUARED = 1.0E-5F;

	@WrapMethod(method = "knockback(DDDLnet/minecraft/world/damagesource/DamageSource;FZ)V")
	private void version$knockback(final double power, final double xd, final double zd, final DamageSource source,
			final float damage, final boolean comesFromEffect, final Operation<Void> original) {
		LivingEntity entity = (LivingEntity) (Object) this;
		if (!VersionRules.isOlder(Features.KNOCKBACK, entity)) {
			original.call(power, xd, zd, source, damage, comesFromEffect);
			return;
		}
		if (entity instanceof LegacyMotion.Holder holder) {
			holder.version$setSpeedToSend(null);
		}
		double x = xd;
		double z = zd;
		while (x * x + z * z < MIN_DIRECTION_SQUARED) {
			x = (entity.getRandom().nextDouble() - entity.getRandom().nextDouble()) * 0.01;
			z = (entity.getRandom().nextDouble() - entity.getRandom().nextDouble()) * 0.01;
		}
		double length = Math.sqrt(x * x + z * z);
		Vec3 speed = entity.getDeltaMovement();
		if (comesFromEffect) {
			if (power > 0.0) {
				entity.setDeltaMovement(speed.x - x / length * power, speed.y + EXTRA_LIFT_1_8_9, speed.z - z / length * power);
				entity.needsSync = true;
			}
			return;
		}
		if (entity.getRandom().nextDouble() < entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) {
			return;
		}
		entity.setDeltaMovement(speed.x / 2.0 - x / length * power, Math.min(speed.y / 2.0 + power, MAX_LIFT_1_8_9),
				speed.z / 2.0 - z / length * power);
		entity.needsSync = true;
	}
}
