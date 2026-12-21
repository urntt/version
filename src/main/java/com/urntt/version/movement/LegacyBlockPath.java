package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.movement.EntityFluidAccessor;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Minecraft 1.8.9's rule for which blocks a move touches ({@link Features#BLOCK_PATH}). See {@code docs/behavior.md}.
 *
 * <p>1.8.9 applied the effects of the blocks the box was in at the end of a move ({@code Entity.checkBlockCollision}),
 * so a move that passed through a block in one tick, and left it, was not affected by it. The current game goes
 * through every block along the move.
 */
public final class LegacyBlockPath {
	/** How close a step's end must be to the player's position to count as the end of the tick's movement. */
	private static final double SAME_POSITION = 1.0E-10;

	private LegacyBlockPath() {
	}

	/** Whether {@code entity} is a player whose moves follow 1.8.9's rule, on its side: the local player, or the server's. */
	public static boolean appliesTo(final Entity entity) {
		return entity instanceof Player player && (player.isLocalPlayer() || !player.level().isClientSide())
				&& VersionRules.is(Features.BLOCK_PATH, GameVersion.V1_8_9, player);
	}

	/** Whether a step of the movement ends where {@code entity} is now, at the end of the tick's movement. */
	public static boolean endsWhereEntityIs(final Entity entity, final Vec3 stepEnd) {
		return stepEnd.distanceToSqr(entity.position()) < SAME_POSITION;
	}

	/** Marks the water a move from {@code from} to {@code to} passed through, as the current game's server does. */
	public static void markWaterAlong(final Player player, final Vec3 from, final Vec3 to, final AABB box) {
		BlockGetter.forEachBlockIntersectedBetween(from, to, box, (pos, iteration) -> {
			FluidState fluid = player.level().getFluidState(pos);
			if (player.collidedWithFluid(fluid, pos, from, to)) {
				((EntityFluidAccessor) player).version$fluidInteraction().visitedFluidDuringMovement(fluid.getType());
			}
			return true;
		});
	}
}
