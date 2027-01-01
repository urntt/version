package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LadderBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: ladders. */
@Mixin(LadderBlock.class)
public abstract class AttachedLadderMixin {
	@Inject(method = "canAttachTo", at = @At("HEAD"), cancellable = true)
	private void version$hold(final BlockGetter level, final BlockPos support, final Direction side,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(LegacySupports.holdsSides(level, support));
		}
	}
}
