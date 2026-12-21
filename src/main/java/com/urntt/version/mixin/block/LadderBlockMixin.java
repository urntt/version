package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.level.block.LadderBlock;

/**
 * {@link Features#LADDER_SHAPE}: 1.8.9's ladder was 2/16 thick ({@code LadderBlock.method_9529}); its collision is its
 * outline.
 */
@Mixin(LadderBlock.class)
public abstract class LadderBlockMixin {
	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyLadder(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.LADDER_SHAPE, level, context)) {
			return LegacyShapes.LADDER.get(state.getValue(LadderBlock.FACING));
		}
		return original.call(state, level, pos, context);
	}
}
