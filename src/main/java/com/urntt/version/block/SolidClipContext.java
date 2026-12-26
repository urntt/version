package com.urntt.version.block;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Looks along a line like 1.8.9's full buckets ({@code World.rayTrace} with {@code ignoreBlockWithoutBoundingBox}): at the
 * outlines of blocks, but past those that players can walk through.
 */
public final class SolidClipContext extends ClipContext {
	private final CollisionContext player;

	public SolidClipContext(final Vec3 from, final Vec3 to, final ClipContext.Fluid fluid, final Player player) {
		super(from, to, ClipContext.Block.OUTLINE, fluid, player);
		this.player = CollisionContext.of(player);
	}

	@Override
	public VoxelShape getBlockShape(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return isSolid(state) || !state.getCollisionShape(level, pos, this.player).isEmpty()
				? super.getBlockShape(state, level, pos) : Shapes.empty();
	}

	/** Thin snow and carpets stop nobody in some versions, but 1.8.9 still gave them a flat collision box. */
	private static boolean isSolid(final BlockState state) {
		return state.getBlock() instanceof SnowLayerBlock || state.getBlock() instanceof CarpetBlock;
	}
}
