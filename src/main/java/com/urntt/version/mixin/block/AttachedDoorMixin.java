package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: doors. */
@Mixin(DoorBlock.class)
public abstract class AttachedDoorMixin {
	@Inject(method = "canSurvive", at = @At("HEAD"), cancellable = true)
	private void version$hold(final BlockState state, final LevelReader level, final BlockPos pos,
			final CallbackInfoReturnable<Boolean> cir) {
		if (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER && LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(LegacySupports.holdsOnTop(level, pos.below()));
		}
	}
}
