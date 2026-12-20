package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * {@link Features#REGEN}: vanilla's {@code FoodData.tick} heals quickly from saturation every 10 ticks while the food
 * level is full, and otherwise heals 1 every 80 ticks from 18 food for 6 exhaustion. 1.8.9 ({@code HungerManager.update})
 * only had the second way, for 3 exhaustion.
 */
@Mixin(FoodData.class)
public abstract class FoodDataMixin {
	/** A food level no player reaches, so that the quick healing never starts. */
	@Unique
	private static final int UNREACHABLE_FOOD = Integer.MAX_VALUE;
	@Unique
	private static final float HEALING_EXHAUSTION_1_8_9 = 3.0F;

	@ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "intValue=20"))
	private int version$noQuickHealing(final int fullFood, @Local(argsOnly = true) final ServerPlayer player) {
		return VersionRules.is(Features.REGEN, GameVersion.V1_8_9, player) ? UNREACHABLE_FOOD : fullFood;
	}

	@ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;addExhaustion(F)V", ordinal = 1))
	private float version$healingExhaustion(final float exhaustion, @Local(argsOnly = true) final ServerPlayer player) {
		return VersionRules.is(Features.REGEN, GameVersion.V1_8_9, player) ? HEALING_EXHAUSTION_1_8_9 : exhaustion;
	}
}
