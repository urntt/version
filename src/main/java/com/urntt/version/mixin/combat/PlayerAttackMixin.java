package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyMotion;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A player's melee hit ({@code Player.attack}), compared with 1.8.9's {@code PlayerEntity.attack}. Each feature follows
 * the attacker's side: the server's version on the server, which deals the damage, and the client's when the client
 * simulates the hit for its effects.
 *
 * <ul>
 *   <li>{@link Features#ATTACK_COOLDOWN}: vanilla scales the damage with the attack strength (0.2 + 0.8 · strength² for
 *       the base damage, the strength itself for the enchantments' bonus) and requires nearly full strength for
 *       critical, sprinting and sweeping hits. 1.8.9 had no attack strength, so every hit counts as full strength.</li>
 *   <li>{@link Features#SWEEP}: 1.8.9 had no sweeping hits.</li>
 *   <li>{@link Features#CRITS}: vanilla's critical hit rules out sprinting; 1.8.9's did not. The other conditions are
 *       the same; full strength comes with the attack cooldown.</li>
 *   <li>{@link Features#KNOCKBACK}: the extra knockback is half of the Knockback enchantment's level
 *       ({@code getKnockback}) plus 0.5 for a sprinting hit, as in 1.8.9, except that vanilla only adds the 0.5 for a
 *       hit at full strength. {@link LivingEntityKnockbackMixin} applies it the 1.8.9 way.</li>
 *   <li>{@link Features#ATTACK_EXHAUSTION}: a hit costs 0.1 exhaustion; 1.8.9's cost 0.3.</li>
 * </ul>
 */
@Mixin(Player.class)
public abstract class PlayerAttackMixin {
	/** The extra knockback a sprinting hit adds, at any attack strength in 1.8.9. */
	@Unique
	private static final float SPRINT_KNOCKBACK = 0.5F;
	@Unique
	private static final float ATTACK_EXHAUSTION_1_8_9 = 0.3F;

	@ModifyExpressionValue(method = "attack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getAttackStrengthScale(F)F"))
	private float version$attackStrength(final float strength) {
		return this.version$is(Features.ATTACK_COOLDOWN) ? 1.0F : strength;
	}

	@ModifyExpressionValue(method = "attack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;baseDamageScaleFactor()F"))
	private float version$damageScale(final float scale) {
		return this.version$is(Features.ATTACK_COOLDOWN) ? 1.0F : scale;
	}

	@ModifyExpressionValue(method = "attack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSweepAttack(ZZZ)Z"))
	private boolean version$sweep(final boolean sweep) {
		return sweep && !this.version$is(Features.SWEEP);
	}

	@ModifyExpressionValue(method = "canCriticalAttack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z"))
	private boolean version$sprintingRulesOutCrits(final boolean sprinting) {
		return sprinting && !this.version$is(Features.CRITS);
	}

	@WrapOperation(method = "attack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;causeExtraKnockback(Lnet/minecraft/world/entity/Entity;FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/damagesource/DamageSource;FZ)V"))
	private void version$extraKnockback(final Player player, final Entity target, final float strength, final Vec3 oldMovement,
			final DamageSource source, final float damage, final boolean comesFromEffect, final Operation<Void> original) {
		float applied = strength;
		if (VersionRules.isOlder(Features.KNOCKBACK, player)) {
			applied = ((LivingEntityAccessor) player).version$getKnockback(target, source)
					+ (player.isSprinting() ? SPRINT_KNOCKBACK : 0.0F);
		}
		original.call(player, target, applied, oldMovement, source, damage, comesFromEffect);
	}

	/** 1.7.10 sent a hit's speed with the server's next tick and kept it, so that the next hit adds to it. */
	@ModifyExpressionValue(method = "causeExtraKnockback",
			at = @At(value = "FIELD", target = "Lnet/minecraft/world/entity/Entity;syncVelocity:Z", opcode = Opcodes.GETFIELD))
	private boolean version$sendSpeedNow(final boolean sync, final Entity target) {
		if (!sync || !(target instanceof ServerPlayer player)
				|| !VersionRules.is(Features.KNOCKBACK, GameVersion.V1_7_10, target)) {
			return sync;
		}
		LegacyMotion.hit((Player) (Object) this, player);
		return false;
	}

	@ModifyArg(method = "attack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
	private float version$attackExhaustion(final float exhaustion) {
		return this.version$is(Features.ATTACK_EXHAUSTION) ? ATTACK_EXHAUSTION_1_8_9 : exhaustion;
	}

	@Unique
	private boolean version$is(final Feature feature) {
		return VersionRules.is(feature, GameVersion.V1_8_9, (Player) (Object) this);
	}
}
