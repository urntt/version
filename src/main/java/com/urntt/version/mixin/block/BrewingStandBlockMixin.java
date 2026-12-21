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
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.BrewingStandBlock;

/**
 * {@link Features#BREWING_STAND_SHAPE}: 1.8.9's brewing stand collided with its rod and a base the whole block wide
 * ({@code BrewingStandBlock.method_0_649}), and its outline was the base alone.
 */
@Mixin(BrewingStandBlock.class)
public abstract class BrewingStandBlockMixin extends BaseEntityBlock {
	private BrewingStandBlockMixin(final Properties properties) {
		super(properties);
	}

	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyOutline(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.BREWING_STAND_SHAPE, level, context)) {
			return LegacyShapes.BREWING_STAND_BASE;
		}
		return original.call(state, level, pos, context);
	}

	@Override
	protected VoxelShape getCollisionShape(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context) {
		if (LegacyShapes.applies(Features.BREWING_STAND_SHAPE, level, context)) {
			return LegacyShapes.BREWING_STAND;
		}
		return super.getCollisionShape(state, level, pos, context);
	}
}
