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
import net.minecraft.world.level.block.AnvilBlock;

/**
 * {@link Features#ANVIL_SHAPE}: 1.8.9's anvil was one box, 12/16 wide across its facing's axis and the whole block high
 * and long ({@code AnvilBlock.method_9529}), for collision and outline.
 */
@Mixin(AnvilBlock.class)
public abstract class AnvilBlockMixin {
	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyAnvil(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.ANVIL_SHAPE, level, context)) {
			return LegacyShapes.ANVIL.get(state.getValue(AnvilBlock.FACING).getAxis());
		}
		return original.call(state, level, pos, context);
	}
}
