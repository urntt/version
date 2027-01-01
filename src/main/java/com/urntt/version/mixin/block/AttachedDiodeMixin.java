package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.DiodeBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: repeaters and comparators. */
@Mixin(DiodeBlock.class)
public abstract class AttachedDiodeMixin {
	@Inject(method = "canSurviveOn", at = @At("HEAD"), cancellable = true)
	private void version$hold(final LevelReader level, final BlockPos below, final BlockState stateBelow,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(LegacySupports.holdsOnTop(level, below));
		}
	}
}
