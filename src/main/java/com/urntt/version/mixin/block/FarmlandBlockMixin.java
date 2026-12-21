package com.urntt.version.mixin.block;

import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * {@link Features#FARMLAND_SHAPE}: 1.8.9's farmland collided as a whole block ({@code FarmlandBlock.method_9549}),
 * although its outline was 15/16 high, as now.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandBlockMixin extends Block {
	private FarmlandBlockMixin(final Properties properties) {
		super(properties);
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context) {
		if (LegacyShapes.applies(Features.FARMLAND_SHAPE, level, context)) {
			return Shapes.block();
		}
		return super.getCollisionShape(state, level, pos, context);
	}
}
