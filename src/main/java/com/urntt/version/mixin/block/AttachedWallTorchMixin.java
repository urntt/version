package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.WallTorchBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: torches at walls. Those of redstone ask here, too. */
@Mixin(WallTorchBlock.class)
public abstract class AttachedWallTorchMixin {
	@Inject(method = "canSurvive(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true)
	private static void version$hold(final LevelReader level, final BlockPos pos, final Direction facing,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(LegacySupports.isOpaqueAndFull(level, pos.relative(facing.getOpposite())));
		}
	}
}
