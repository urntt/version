package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.block.LegacyShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.8.9's collision and outline of the blocks that inherit theirs from {@code CrossCollisionBlock}: see
 * {@link LegacyShapeBlock}.
 */
@Mixin(CrossCollisionBlock.class)
public abstract class CrossCollisionBlockMixin {
	@ModifyReturnValue(method = "getCollisionShape", at = @At("RETURN"))
	private VoxelShape version$legacyCollision(final VoxelShape shape, final BlockState state, final BlockGetter level,
			final BlockPos pos, final CollisionContext context) {
		if ((Object) this instanceof LegacyShapeBlock block) {
			VoxelShape legacy = block.version$legacyCollision(state, level, context);
			return legacy != null ? legacy : shape;
		}
		return shape;
	}

	@ModifyReturnValue(method = "getShape", at = @At("RETURN"))
	private VoxelShape version$legacyOutline(final VoxelShape shape, final BlockState state, final BlockGetter level,
			final BlockPos pos, final CollisionContext context) {
		if ((Object) this instanceof LegacyShapeBlock block) {
			VoxelShape legacy = block.version$legacyInheritedOutline(state, level, context);
			return legacy != null ? legacy : shape;
		}
		return shape;
	}
}
