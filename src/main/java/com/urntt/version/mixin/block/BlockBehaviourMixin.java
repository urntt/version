package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.block.LegacyShapeBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 1.8.9's collision of the blocks that inherit theirs from {@code BlockBehaviour}: see {@link LegacyShapeBlock}.
 */
@Mixin(BlockBehaviour.class)
public abstract class BlockBehaviourMixin {
	@ModifyReturnValue(method = "getCollisionShape", at = @At("RETURN"))
	private VoxelShape version$legacyCollision(final VoxelShape shape, final BlockState state, final BlockGetter level,
			final BlockPos pos, final CollisionContext context) {
		if ((Object) this instanceof LegacyShapeBlock block) {
			VoxelShape legacy = block.version$legacyCollision(state, level, context);
			return legacy != null ? legacy : shape;
		}
		return shape;
	}
}
