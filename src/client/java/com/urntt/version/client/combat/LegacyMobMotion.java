package com.urntt.version.client.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.client.mixin.combat.AbstractInterpolationHandlerInvoker;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.AbstractInterpolationHandler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;

/**
 * {@link Features#MOB_MOTION}: the client moves mobs by their speed as 1.7.10 did. After following the server's
 * position, each tick runs the mob's own movement without input: its speed, gravity, friction, and collisions. The
 * server sends the speed when it changes, for example after a hit.
 */
public final class LegacyMobMotion {
	/** The mob whose movement runs right now. Only the client's thread sets it; no entity of the server's equals it. */
	private static volatile @Nullable Entity simulated;

	private LegacyMobMotion() {
	}

	/** Whether the client moves {@code entity} itself. Mobs without AI do not move on the server either. */
	public static boolean applies(final LivingEntity entity) {
		return entity.level().isClientSide() && entity instanceof Mob mob && !mob.isNoAi()
				&& VersionRules.clientIs(Features.MOB_MOTION, GameVersion.V1_7_10);
	}

	/** Whether the movement of {@code entity} runs right now, so that the game lets it move and collide. */
	public static boolean simulates(final Entity entity) {
		return simulated == entity;
	}

	/** Runs {@code movement}, the movement of {@code mob} for this tick. */
	public static void simulate(final LivingEntity mob, final Runnable movement) {
		simulated = mob;
		try {
			movement.run();
		} finally {
			simulated = null;
		}
		// The current game would move the position it is following along with the mob; 1.7.10 kept the server's.
		if (mob.getInterpolation() instanceof AbstractInterpolationHandler handler) {
			((AbstractInterpolationHandlerInvoker) handler).version$setLastPositionAndRotation();
		}
	}
}
