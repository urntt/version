package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#SHARPNESS}: the weapon's enchantments add their damage in {@code EnchantmentHelper.modifyDamage},
 * for players' and mobs' hits. With 1.8.9, for the server's version, Sharpness adds 1.25 per level instead of
 * vanilla's 1 + 0.5 per level above the first. Smite and Bane of Arthropods add 2.5 per level in both versions.
 */
@Mixin(EnchantmentHelper.class)
public abstract class EnchantmentHelperMixin {
	@WrapMethod(method = "modifyDamage")
	private static float version$sharpness(final ServerLevel level, final ItemStack weapon, final Entity victim,
			final DamageSource source, final float damage, final Operation<Float> original) {
		float modified = original.call(level, weapon, victim, source, damage);
		return VersionRules.server(Features.SHARPNESS) == GameVersion.V1_8_9 ? LegacyDamage.withSharpness1_8_9(level, weapon, modified) : modified;
	}
}
