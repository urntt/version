package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#CARPET_SHAPE}: 1.7.10's carpets collided as a box without any height ({@code CarpetBlock}), so players
 * stood on the block below; their outline was 1/16 high, as now.
 */
@Mixin(CarpetBlock.class)
public abstract class CarpetBlockMixin implements LegacyShapeBlock {
	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.CARPET_SHAPE, level, context) ? Shapes.empty() : null;
	}
}
