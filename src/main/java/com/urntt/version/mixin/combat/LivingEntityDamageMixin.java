package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyDamage;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Damage numbers of the entity that takes the damage or has the effect, with the server's version (all of this only
 * runs on the server).
 *
 * <ul>
 *   <li>{@link Features#SWORD_BLOCK}: while a player holds a sword up, damage that armor reduces became (1 + damage) / 2
 *       before the armor ({@code PlayerEntity.applyDamage}).</li>
 *   <li>{@link Features#ARMOR}: vanilla's armor ({@code CombatRules.getDamageAfterAbsorb}) takes a share that shrinks
 *       with the damage and grows with the armor's toughness. 1.8.9 took 1/25 of the damage per point
 *       ({@link LegacyDamage#afterArmor1_8_9}).</li>
 *   <li>{@link Features#PROTECTION}: the armor's protection enchantments ({@code EnchantmentHelper.getDamageProtection})
 *       count the 1.8.9 way ({@link LegacyDamage#protection1_8_9}).</li>
 *   <li>{@link Features#STRENGTH}: Strength and Weakness put 1.8.9's attack damage modifiers on the entity's attributes
 *       when they start or change ({@link LegacyDamage#effectDamage}), with vanilla's modifier ids, so they are removed
 *       as usual.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
	/** The share of the damage, plus 1, that a sword held up let through in 1.8.9. */
	@Unique
	private static final float SWORD_BLOCK_SHARE_1_8_9 = 0.5F;

	@ModifyVariable(method = "getDamageAfterArmorAbsorb", at = @At("HEAD"), argsOnly = true)
	private float version$swordBlock(final float damage, @Local(argsOnly = true) final DamageSource source) {
		LivingEntity entity = (LivingEntity) (Object) this;
		if (entity instanceof Player && entity.isUsingItem() && entity.getUseItem().is(ItemTags.SWORDS) && damage > 0.0F
				&& !source.is(DamageTypeTags.BYPASSES_ARMOR) && this.version$is(Features.SWORD_BLOCK)) {
			return (1.0F + damage) * SWORD_BLOCK_SHARE_1_8_9;
		}
		return damage;
	}

	@WrapOperation(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
	private float version$armor(final LivingEntity victim, final float damage, final DamageSource source, final float armor,
			final float toughness, final Operation<Float> original) {
		return this.version$is(Features.ARMOR) ? LegacyDamage.afterArmor1_8_9(damage, armor) : original.call(victim, damage, source, armor, toughness);
	}

	@WrapOperation(method = "getDamageAfterMagicAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageProtection(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/damagesource/DamageSource;)F"))
	private float version$protection(final ServerLevel level, final LivingEntity victim, final DamageSource source,
			final Operation<Float> original) {
		return this.version$is(Features.PROTECTION) ? LegacyDamage.protection1_8_9(level, victim, source) : original.call(level, victim, source);
	}

	@WrapOperation(method = {"onEffectAdded", "onEffectUpdated"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/effect/MobEffect;addAttributeModifiers(Lnet/minecraft/world/entity/ai/attributes/AttributeMap;I)V"))
	private void version$effectDamage(final MobEffect effect, final AttributeMap attributes, final int amplifier,
			final Operation<Void> original) {
		if (!this.version$is(Features.STRENGTH)) {
			original.call(effect, attributes, amplifier);
			return;
		}
		// The same as vanilla's addAttributeModifiers, with 1.8.9's attack damage modifier where it has one.
		effect.createModifiers(amplifier, (attribute, modifier) -> {
			AttributeInstance instance = attributes.getInstance(attribute);
			if (instance == null) {
				return;
			}
			AttributeModifier legacy = attribute.equals(Attributes.ATTACK_DAMAGE) ? LegacyDamage.effectDamage(effect, modifier, amplifier) : null;
			AttributeModifier applied = legacy != null ? legacy : modifier;
			instance.removeModifier(applied.id());
			instance.addPermanentModifier(applied);
		});
	}

	@Unique
	private boolean version$is(final Feature feature) {
		return VersionRules.is(feature, GameVersion.V1_8_9, (LivingEntity) (Object) this);
	}
}
