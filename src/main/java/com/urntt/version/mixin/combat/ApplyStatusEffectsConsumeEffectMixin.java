package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * {@link Features#NOTCH_APPLE}: vanilla's enchanted golden apple gives Regeneration II for 20 seconds, Absorption IV for
 * 2 minutes, and Resistance and Fire Resistance for 5 minutes. 1.8.9's ({@code GoldenAppleItem}) gave Absorption I for
 * 2 minutes, Regeneration V for 30 seconds, and the same Resistance and Fire Resistance. The normal golden apple is the
 * same in both versions.
 */
@Mixin(ApplyStatusEffectsConsumeEffect.class)
public abstract class ApplyStatusEffectsConsumeEffectMixin {
	@Unique
	private static List<MobEffectInstance> version$enchantedApple1_8_9() {
		return List.of(new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0), new MobEffectInstance(MobEffects.REGENERATION, 600, 4),
				new MobEffectInstance(MobEffects.RESISTANCE, 6000, 0), new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0));
	}

	@WrapMethod(method = "apply")
	private boolean version$enchantedApple(final Level level, final ItemStack stack, final LivingEntity user, final Operation<Boolean> original) {
		if (!stack.is(Items.ENCHANTED_GOLDEN_APPLE) || !VersionRules.is(Features.NOTCH_APPLE, GameVersion.V1_8_9, user)) {
			return original.call(level, stack, user);
		}
		boolean applied = false;
		for (MobEffectInstance effect : version$enchantedApple1_8_9()) {
			applied |= user.addEffect(effect);
		}
		return applied;
	}
}
