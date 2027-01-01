package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: tripwire hooks. */
@Mixin(TripWireHookBlock.class)
public abstract class AttachedHookMixin {
	@Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
	private void version$hold(final BlockState state, final LevelReader level, final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(LegacySupports.holdsSides(level, pos.relative(state.getValue(TripWireHookBlock.FACING).getOpposite())));
		}
	}
}
