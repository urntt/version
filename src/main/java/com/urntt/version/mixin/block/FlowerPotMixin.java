package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#FREE_PLACING}: 1.8.9's flower pots fall when the block below them goes. */
@Mixin(FlowerPotBlock.class)
public abstract class FlowerPotMixin {
	@Inject(method = "updateShape", at = @At("HEAD"), cancellable = true)
	private void version$fall(final BlockState state, final LevelReader level, final ScheduledTickAccess ticks, final BlockPos pos,
			final Direction direction, final BlockPos neighborPos, final BlockState neighbor, final RandomSource random,
			final CallbackInfoReturnable<BlockState> cir) {
		if (direction == Direction.DOWN && LegacySupports.isOlder(level, Features.FREE_PLACING) && !LegacySupports.holdsOnTop(level, neighborPos)) {
			cir.setReturnValue(Blocks.AIR.defaultBlockState());
		}
	}
}
