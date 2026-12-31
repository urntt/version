package com.urntt.version.mob;

import com.urntt.version.feature.Features;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;

/**
 * {@link Features#SKELETON_FIGHT}: how skeletons of 1.8.9 fought with their bows ({@code ProjectileAttackGoal}). They stood still
 * once they had seen their target for a second, and shot faster but weaker the closer it was.
 */
public final class OlderBowFight<T extends Monster & RangedAttackMob> {
	private static final int SHORTEST_BREAK = 20;
	private static final int LONGEST_BREAK = 60;
	private static final int NOTICE_TICKS = 20;
	private static final float LEAST_POWER = 0.1F;
	private static final float TURN = 30.0F;

	private final T mob;
	private final double speed;
	private final float reach;
	private int breakTicks = -1;
	private int seenTicks;

	public OlderBowFight(final T mob, final double speed, final float reach) {
		this.mob = mob;
		this.speed = speed;
		this.reach = reach;
	}

	/** Called when the skeleton stops fighting. */
	public void stop() {
		this.seenTicks = 0;
		this.breakTicks = -1;
	}

	/** One tick of the fight against {@code target}. */
	public void tick(final LivingEntity target) {
		float distance = Mth.sqrt((float) this.mob.distanceToSqr(target));
		boolean isVisible = this.mob.getSensing().hasLineOfSight(target);
		this.seenTicks = isVisible ? this.seenTicks + 1 : 0;
		if (distance <= this.reach && this.seenTicks >= NOTICE_TICKS) {
			this.mob.getNavigation().stop();
		} else {
			this.mob.getNavigation().moveTo(target, this.speed);
		}
		this.mob.getLookControl().setLookAt(target, TURN, TURN);

		this.breakTicks--;
		if (this.breakTicks == 0) {
			if (distance > this.reach || !isVisible) {
				return;
			}
			this.mob.performRangedAttack(target, Math.clamp(distance / this.reach, LEAST_POWER, 1.0F));
		}
		if (this.breakTicks <= 0) {
			this.breakTicks = Mth.floor(distance / this.reach * (LONGEST_BREAK - SHORTEST_BREAK) + SHORTEST_BREAK);
		}
	}
}
