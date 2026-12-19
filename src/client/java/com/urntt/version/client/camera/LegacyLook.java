package com.urntt.version.client.camera;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * 1.8.9's look direction for picking targets ({@code LivingEntity.getRotationVec}): the pitch as the camera has it,
 * but the head's yaw, which the player only sets from its own yaw once per tick ({@code PlayerEntity.tickNewAi}),
 * interpolated between the last two ticks. At a partial tick of 1, the head's yaw of the last tick.
 */
public final class LegacyLook {
	private LegacyLook() {
	}

	public static Vec3 viewVector(final LivingEntity entity, final float partialTicks) {
		float yaw = partialTicks == 1.0F ? entity.yHeadRot : Mth.lerp(partialTicks, entity.yHeadRotO, entity.yHeadRot);
		// 1.8.9's own formula for a direction from a rotation.
		return Vec3.directionFromRotation(entity.getXRot(partialTicks), yaw);
	}
}
