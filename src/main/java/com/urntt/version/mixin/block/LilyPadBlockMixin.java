package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.LilyPadBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#LILY_PAD_SHAPE}: 1.8.9's lily pad was the whole block wide and 0.25/16 high ({@code LilyPadBlock}),
 * and had no collision for boats ({@code LilyPadBlock.method_0_649}).
 */
@Mixin(LilyPadBlock.class)
public abstract class LilyPadBlockMixin implements LegacyShapeBlock {
	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyLilyPad(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.LILY_PAD_SHAPE, level, context)) {
			return LegacyShapes.LILY_PAD;
		}
		return original.call(state, level, pos, context);
	}

	/** No collision for boats; anything else collides with the outline, as {@code BlockBehaviour} has it. */
	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return LegacyShapes.applies(Features.LILY_PAD_SHAPE, level, context)
				&& context instanceof EntityCollisionContext entityContext && entityContext.getEntity() instanceof AbstractBoat
				? Shapes.empty() : null;
	}
}
