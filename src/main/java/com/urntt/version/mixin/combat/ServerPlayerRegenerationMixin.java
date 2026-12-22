package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#PEACEFUL_FOOD}: on peaceful difficulty, 1.7.10 only healed players ({@code PlayerEntity.mobTick}). Since
 * 1.8 it also fills up their food bar, and the current release their saturation ({@code ServerPlayer.tickRegeneration}).
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRegenerationMixin {
	@ModifyExpressionValue(method = "tickRegeneration",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;needsFood()Z"))
	private boolean version$fillFood(final boolean needsFood) {
		return needsFood && !version$onlyHeals();
	}

	@WrapWithCondition(method = "tickRegeneration",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/food/FoodData;setSaturation(F)V"))
	private boolean version$fillSaturation(final FoodData food, final float saturation) {
		return !version$onlyHeals();
	}

	@Unique
	private static boolean version$onlyHeals() {
		return VersionRules.server(Features.PEACEFUL_FOOD) == GameVersion.V1_7_10;
	}
}
