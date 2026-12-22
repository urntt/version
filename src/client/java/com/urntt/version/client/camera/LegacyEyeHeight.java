package com.urntt.version.client.camera;

import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

/**
 * {@link Features#SNEAK_CAMERA} as in 1.7.10: the camera reaches a lower eye height within the tick in which the player
 * starts sneaking, and a higher one over a few ticks, each of which leaves 0.4 of the way. 1.7.10 kept how far sneaking
 * lowered the player ({@code eyeHeightSneakOffset}): the player's tick set it to 0.2, and moving multiplied it by 0.4,
 * which gives 0.08 while sneaking.
 */
public final class LegacyEyeHeight {
	/** What is left of the way up after each tick. */
	private static final float LEFT_PER_TICK = 0.4F;

	private static @Nullable Entity followed;
	private static float previous;
	private static float current;

	private LegacyEyeHeight() {
	}

	/** Called at the end of each client tick, after the player's own tick changed the eye height. */
	public static void tick(final Minecraft client) {
		Entity entity = client.getCameraEntity();
		if (entity == null) {
			// Outside a world; keeping the entity would keep the whole world it was in.
			followed = null;
			return;
		}
		if (client.isPaused()) {
			return;
		}
		float height = entity.getEyeHeight();
		if (entity != followed) {
			followed = entity;
			current = height;
		}
		previous = current;
		current = current > height ? height : height - (height - current) * LEFT_PER_TICK;
	}

	/** The camera's height above {@code entity}'s feet {@code partialTicks} after the last tick. */
	public static float get(final Entity entity, final float partialTicks) {
		return entity == followed ? Mth.lerp(partialTicks, previous, current) : entity.getEyeHeight();
	}
}
