package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.IronBarsBlock;

/**
 * {@link Features#PANE_SHAPE}, for glass panes and iron bars (and every other block made of {@code IronBarsBlock}):
 * 1.8.9's collision and outline from the directions the state connects to ({@link LegacyShapes#paneCollision},
 * {@link LegacyShapes#paneOutline}). The connections themselves stay the current game's.
 */
@Mixin(IronBarsBlock.class)
public abstract class IronBarsBlockMixin extends CrossCollisionBlock {
	private IronBarsBlockMixin(final Properties properties) {
		super(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, properties);
	}

	@Override
	protected VoxelShape getShape(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context) {
		if (LegacyShapes.applies(Features.PANE_SHAPE, level, context)) {
			return LegacyShapes.paneOutline(state.getValue(NORTH), state.getValue(SOUTH), state.getValue(WEST), state.getValue(EAST));
		}
		return super.getShape(state, level, pos, context);
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context) {
		if (LegacyShapes.applies(Features.PANE_SHAPE, level, context)) {
			return LegacyShapes.paneCollision(state.getValue(NORTH), state.getValue(SOUTH), state.getValue(WEST),
					state.getValue(EAST));
		}
		return super.getCollisionShape(state, level, pos, context);
	}
}
