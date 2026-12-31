package com.urntt.version.mixin.light;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.feature.Features;
import com.urntt.version.light.WaterLight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#WATER_LIGHT}: ice is darker inside the more light it takes away, and melts from the same light around it. */
@Mixin(IceBlock.class)
public abstract class MeltingIceMixin {
	@ModifyExpressionValue(method = "randomTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getLightDampening()I"))
	private int version$melt(final int dampening, @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final ServerLevel level) {
		return WaterLight.isOlder(level) ? WaterLight.older(state, dampening) : dampening;
	}
}
