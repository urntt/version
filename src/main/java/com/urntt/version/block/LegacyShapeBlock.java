package com.urntt.version.block;

import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A block whose shape changed since 1.8.9, but whose class inherits the method that returns it. The mixins of these
 * blocks only add this interface, and the classes that declare the methods ask it. Adding an override to the block's
 * class instead would clash with every other mod that adds the same one, as ViaFabricPlus does: depending on the load
 * order, the game would crash or one of the two would be lost.
 */
public interface LegacyShapeBlock {
	/** The block's collision while its feature follows 1.8.9, or {@code null} for the current release's. */
	@Nullable VoxelShape version$legacyCollision(BlockState state, BlockGetter level, CollisionContext context);

	/** The block's outline while its feature follows 1.8.9, or {@code null} for the current release's. */
	default @Nullable VoxelShape version$legacyInheritedOutline(final BlockState state, final BlockGetter level,
			final CollisionContext context) {
		return null;
	}
}
