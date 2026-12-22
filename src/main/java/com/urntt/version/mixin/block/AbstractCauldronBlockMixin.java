package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AbstractCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#CAULDRON_SHAPE}, for every cauldron: 1.8.9's cauldron collided with a floor 5/16 high and walls 2/16
 * thick, without legs ({@code AbstractCauldronBlock.method_0_649}), and its outline was the whole block.
 */
@Mixin(AbstractCauldronBlock.class)
public abstract class AbstractCauldronBlockMixin implements LegacyShapeBlock {
	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyOutline(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.CAULDRON_SHAPE, level, context)) {
			return Shapes.block();
		}
		return original.call(state, level, pos, context);
	}

	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.CAULDRON_SHAPE, level, context) ? LegacyShapes.CAULDRON : null;
	}
}
