package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BODY_TURN}: how a player's body follows their head. Mobs and armor stands have rules of their own in both versions. */
@Mixin(LivingEntity.class)
public abstract class BodyTurnMixin extends Entity {
	@Unique
	private static final float FOLLOWS = 0.3F;
	/** How far the head turns before the body has to come along, and from where on the body moves by itself, and how fast. */
	@Unique
	private static final float FARTHEST = 75.0F;
	@Unique
	private static final float COMFORTABLE = 50.0F;
	@Unique
	private static final float RELAXES = 0.2F;

	@Shadow
	public float yBodyRot;

	private BodyTurnMixin(final EntityType<?> type, final Level level) {
		super(type, level);
	}

	@Unique
	private boolean version$isOlder() {
		return this.level().isClientSide() && VersionRules.client(Features.BODY_TURN) != GameVersion.CURRENT;
	}

	/** 1.8.9 turned the bodies of those who walk backwards to where they go, as far as their heads allow. */
	@ModifyExpressionValue(method = "tick", at = @At(value = "CONSTANT", args = "floatValue=95.0"))
	private float version$walkBackwards(final float angle) {
		return version$isOlder() ? Float.MAX_VALUE : angle;
	}

	@Inject(method = "tickHeadTurn", at = @At("HEAD"), cancellable = true)
	private void version$turnBody(final float target, final CallbackInfo info) {
		if (version$isOlder()) {
			this.yBodyRot += Mth.wrapDegrees(target - this.yBodyRot) * FOLLOWS;
			float ahead = Math.clamp(Mth.wrapDegrees(this.getYRot() - this.yBodyRot), -FARTHEST, FARTHEST);
			this.yBodyRot = this.getYRot() - ahead;
			if (Math.abs(ahead) > COMFORTABLE) {
				this.yBodyRot += ahead * RELAXES;
			}
			info.cancel();
		}
	}
}
