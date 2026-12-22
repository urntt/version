package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#CARPET_SHAPE}: 1.7.10's cakes collided 7/16 high ({@code CakeBlock.getCollisionShape}), although their
 * outline was 8/16 high, as now.
 */
@Mixin(CakeBlock.class)
public abstract class CakeBlockMixin implements LegacyShapeBlock {
	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.CARPET_SHAPE, level, context) ? LegacyShapes.CAKE.get(state.getValue(CakeBlock.BITES)) : null;
	}
}
