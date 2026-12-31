package com.urntt.version.mixin.mob;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mob.OlderBowFight;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SKELETON_FIGHT}, see {@link OlderBowFight}. */
@Mixin(RangedBowAttackGoal.class)
public abstract class RangedBowAttackGoalMixin<T extends Monster & RangedAttackMob> {
	@Shadow
	@Final
	private T mob;
	@Shadow
	@Final
	private double speedModifier;
	@Shadow
	@Final
	private float attackRadiusSqr;

	@Unique
	private @Nullable OlderBowFight<T> version$fight;

	@Inject(method = "tick", at = @At("HEAD"), cancellable = true)
	private void version$fight(final CallbackInfo ci) {
		if (!(this.mob instanceof AbstractSkeleton) || !VersionRules.is(Features.SKELETON_FIGHT, GameVersion.V1_8_9, this.mob)) {
			return;
		}
		LivingEntity target = this.mob.getTarget();
		if (target != null) {
			if (this.version$fight == null) {
				this.version$fight = new OlderBowFight<>(this.mob, this.speedModifier, Mth.sqrt(this.attackRadiusSqr));
			}
			// Skeletons of 1.8.9 did not draw their bow.
			this.mob.stopUsingItem();
			this.version$fight.tick(target);
		}
		ci.cancel();
	}

	@Inject(method = "stop", at = @At("RETURN"))
	private void version$stop(final CallbackInfo ci) {
		if (this.version$fight != null) {
			this.version$fight.stop();
		}
	}
}
