package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.block.LegacyOutlines;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#CROP_OUTLINE}, {@link Features#FENCE_OUTLINE}, {@link Features#WIRE_OUTLINE}, and
 * {@link Features#SMALL_OUTLINE}: a player who looks along a line for the block it meets, with the crosshair or to use a
 * bucket, a boat, or a similar item, meets 1.8.9's outlines. The server looks for the block an item is used on again, so
 * this applies on both sides, each with its own version.
 */
@Mixin(ClipContext.class)
public abstract class ClipContextMixin {
	@Shadow
	@Final
	private ClipContext.Block block;

	@Shadow
	@Final
	private CollisionContext collisionContext;

	@ModifyReturnValue(method = "getBlockShape", at = @At("RETURN"))
	private VoxelShape version$legacyOutline(final VoxelShape shape, final BlockState state, final BlockGetter level,
			final BlockPos pos) {
		if (this.block == ClipContext.Block.OUTLINE && this.collisionContext instanceof EntityCollisionContext context
				&& context.getEntity() instanceof Player player) {
			return LegacyOutlines.aimed(state, level, pos, shape, feature -> VersionRules.version(feature, player));
		}
		return shape;
	}
}
