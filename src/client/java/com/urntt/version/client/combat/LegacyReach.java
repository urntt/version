package com.urntt.version.client.combat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * How far a player in creative mode reached entities in 1.8.9 ({@code GameRenderer.updateTargetedEntity}): the game looked
 * for them within 6 blocks, but not behind what it took for the target block. When the player aimed at no block, that was
 * the last block of air (or anything else that cannot be aimed at) they looked into within the reach for blocks, at the
 * side the view enters it by.
 */
public final class LegacyReach {
	private static final double FARTHEST = 6.0;

	private LegacyReach() {
	}

	/** The reach for entities of a player who looks through {@code camera} and reaches blocks within {@code blockReach}. */
	public static double creative(final Entity camera, final double blockReach, final float partialTicks) {
		if (camera.pick(blockReach, partialTicks, false).getType() != HitResult.Type.MISS) {
			return FARTHEST;
		}
		Vec3 from = camera.getEyePosition(partialTicks);
		Vec3 to = from.add(camera.getViewVector(partialTicks).scale(blockReach));
		Level level = camera.level();
		BlockPos start = BlockPos.containing(from);
		BlockPos[] last = new BlockPos[1];
		BlockGetter.traverseBlocks(from, to, level, (world, pos) -> {
			if (!pos.equals(start) && world.getBlockState(pos).getShape(world, pos).isEmpty()) {
				last[0] = pos.immutable();
			}
			return null;
		}, world -> null);
		return last[0] == null ? FARTHEST : new AABB(last[0]).clip(from, to).map(from::distanceTo).orElse(FARTHEST);
	}
}
