package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#FARMLAND_SHAPE}: 1.8.9's farmland collided as a whole block ({@code FarmlandBlock.method_9549}),
 * although its outline was 15/16 high, as now.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin implements LegacyShapeBlock {
	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.FARMLAND_SHAPE, level, context) ? Shapes.block() : null;
	}
}
