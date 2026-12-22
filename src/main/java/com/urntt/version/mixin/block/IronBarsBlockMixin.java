package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#PANE_SHAPE}, for glass panes and iron bars (and every other block made of {@code IronBarsBlock}):
 * 1.8.9's collision and outline from the directions the state connects to ({@link LegacyShapes#paneCollision},
 * {@link LegacyShapes#paneOutline}). The connections themselves stay the current game's.
 */
@Mixin(IronBarsBlock.class)
public abstract class IronBarsBlockMixin implements LegacyShapeBlock {
	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.PANE_SHAPE, level, context)
				? LegacyShapes.paneCollision(state.getValue(CrossCollisionBlock.NORTH), state.getValue(CrossCollisionBlock.SOUTH),
						state.getValue(CrossCollisionBlock.WEST), state.getValue(CrossCollisionBlock.EAST))
				: null;
	}

	@Override
	public @Nullable VoxelShape version$legacyInheritedOutline(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.PANE_SHAPE, level, context)
				? LegacyShapes.paneOutline(state.getValue(CrossCollisionBlock.NORTH), state.getValue(CrossCollisionBlock.SOUTH),
						state.getValue(CrossCollisionBlock.WEST), state.getValue(CrossCollisionBlock.EAST))
				: null;
	}
}
