package com.urntt.version.mixin.light;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.light.WaterLight;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.FrostedIceBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same as {@link MeltingIceMixin} for the ice of Frost Walker. */
@Mixin(FrostedIceBlock.class)
public abstract class FrostedIceMixin {
	@ModifyExpressionValue(method = "shouldEnvironmentIncreaseCracking", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getLightDampening()I"))
	private int version$melt(final int dampening, @Local(argsOnly = true) final BlockState state, @Local(argsOnly = true) final ServerLevel level) {
		return WaterLight.isOlder(level) ? WaterLight.older(state, dampening) : dampening;
	}
}
