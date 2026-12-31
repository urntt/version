package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.feature.Features;
import com.urntt.version.survival.OlderExhaustion;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#EXHAUSTION} for the Hunger effect. */
@Mixin(targets = "net.minecraft.world.effect.HungerMobEffect")
public abstract class HungerMobEffectMixin {
	@WrapOperation(method = "applyEffectTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
	private void version$hunger(final Player player, final float exhaustion, final Operation<Void> original) {
		original.call(player, OlderExhaustion.of(player, exhaustion, OlderExhaustion.HUNGER));
	}
}
