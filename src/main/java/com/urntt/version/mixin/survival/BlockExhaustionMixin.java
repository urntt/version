package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.feature.Features;
import com.urntt.version.survival.OlderExhaustion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#EXHAUSTION} for mining. */
@Mixin(Block.class)
public abstract class BlockExhaustionMixin {
	@ModifyArg(method = "playerDestroy", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;causeFoodExhaustion(F)V"))
	private float version$mine(final float exhaustion, @Local(argsOnly = true) final ServerPlayer player) {
		return OlderExhaustion.of(player, exhaustion, OlderExhaustion.MINE);
	}
}
