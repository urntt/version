package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.block.LegacyOutlines;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The outline drawn around the block the player aims at follows what the player aims at (see {@code ClipContextMixin}),
 * and {@link Features#STAIR_OUTLINE}: 1.8.9's around stairs was the whole block.
 */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
	@WrapOperation(method = "extractBlockOutline", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
	private VoxelShape version$legacyOutline(final BlockState state, final BlockGetter level, final BlockPos pos,
			final CollisionContext context, final Operation<VoxelShape> original) {
		return LegacyOutlines.drawn(state, level, pos, original.call(state, level, pos, context), VersionRules::client);
	}
}
