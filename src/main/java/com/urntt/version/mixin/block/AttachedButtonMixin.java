package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: buttons and levers. */
@Mixin(FaceAttachedHorizontalDirectionalBlock.class)
public abstract class AttachedButtonMixin {
	@Inject(method = "canAttach", at = @At("HEAD"), cancellable = true)
	private static void version$hold(final LevelReader level, final BlockPos pos, final Direction direction,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(direction == Direction.DOWN
					? LegacySupports.holdsOnTop(level, pos.below()) : LegacySupports.holdsSides(level, pos.relative(direction)));
		}
	}
}
