package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#FREE_TRAPDOOR}: 1.8.9's trapdoors fall when the block at their hinges goes. */
@Mixin(TrapDoorBlock.class)
public abstract class TrapdoorMixin {
	@Inject(method = "neighborChanged", at = @At("HEAD"), cancellable = true)
	private void version$fall(final BlockState state, final Level level, final BlockPos pos, final Block block, final @Nullable Orientation orientation,
			final boolean movedByPiston, final CallbackInfo ci) {
		if (!level.isClientSide() && LegacySupports.isOlder(level, Features.FREE_TRAPDOOR)
				&& !LegacySupports.holdsTrapdoor(level, pos.relative(state.getValue(TrapDoorBlock.FACING).getOpposite()))) {
			level.destroyBlock(pos, true);
			ci.cancel();
		}
	}
}
