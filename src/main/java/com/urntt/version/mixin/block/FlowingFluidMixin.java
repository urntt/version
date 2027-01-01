package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.block.LegacyWater;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#WATERLOGGING}: where 1.8.9's water and lava flow. */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
	@Inject(method = "canHoldSpecificFluid", at = @At("HEAD"), cancellable = true)
	private static void version$flowInto(final BlockGetter level, final BlockPos pos, final BlockState state, final FluidState fluid,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacyWater.isDry(level, state.getBlock())) {
			cir.setReturnValue(LegacyWater.isWashedAway(level, state.getBlock()));
		}
	}

	@WrapOperation(method = "spreadTo", constant = @Constant(classValue = LiquidBlockContainer.class, ordinal = 0))
	private boolean version$takesWater(final Object block, final Operation<Boolean> original, @Local(argsOnly = true) final LevelAccessor level) {
		return original.call(block) && !LegacyWater.isWashedAway(level, (Block) block);
	}
}
