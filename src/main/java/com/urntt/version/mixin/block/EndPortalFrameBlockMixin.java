package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.block.LegacyShapeBlock;
import com.urntt.version.block.LegacyShapes;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.EndPortalFrameBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#END_PORTAL_FRAME_SHAPE}: 1.8.9's end portal frame collided with an eye 6/16 wide
 * ({@code EndPortalFrameBlock.method_0_649}), and its outline left the eye out.
 */
@Mixin(EndPortalFrameBlock.class)
public abstract class EndPortalFrameBlockMixin implements LegacyShapeBlock {
	@WrapMethod(method = "getShape")
	private VoxelShape version$legacyOutline(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		if (LegacyShapes.applies(Features.END_PORTAL_FRAME_SHAPE, level, context)) {
			return LegacyShapes.END_PORTAL_FRAME;
		}
		return original.call(state, level, pos, context);
	}

	@Override
	public @Nullable VoxelShape version$legacyCollision(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		if (!LegacyShapes.applies(Features.END_PORTAL_FRAME_SHAPE, level, context)) {
			return null;
		}
		return state.getValue(EndPortalFrameBlock.HAS_EYE) ? LegacyShapes.END_PORTAL_FRAME_WITH_EYE
				: LegacyShapes.END_PORTAL_FRAME;
	}
}
