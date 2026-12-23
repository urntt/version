package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#ENTITY_PUSH}: in each tick, vanilla lets a living entity push those that touch it, and on the client
 * the local player ({@code LivingEntity.pushEntities}). 1.8.9 pushed only on the server, which does not tell a player
 * about it, and those within 0.2 blocks beside the box ({@code LivingEntity.tickCramming}); it also moved entities on
 * ladders and dying ones. The force has stayed the same.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityPushMixin {
	@Unique
	private static final double REACH_1_8_9 = 0.2F;

	@Shadow
	protected abstract void doPush(Entity entity);

	/** Only leaves out the pushing: the damage in a crowd, which 1.8.9 did not have, stays with those that touch. */
	@WrapWithCondition(method = "pushEntities",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;doPush(Lnet/minecraft/world/entity/Entity;)V"))
	private boolean version$pushesOnTouch(final LivingEntity self, final Entity other) {
		return !this.version$pushesLikeOld();
	}

	/** At every return, because vanilla returns early when nothing touches the entity. */
	@Inject(method = "pushEntities", at = @At("RETURN"))
	private void version$pushNearby(final CallbackInfo ci) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (self.level().isClientSide() || !this.version$pushesLikeOld()) {
			return;
		}
		for (Entity other : self.level().getEntities(self, self.getBoundingBox().inflate(REACH_1_8_9, 0.0, REACH_1_8_9),
				EntitySelector.pushableBy(self))) {
			this.doPush(other);
		}
	}

	@ModifyExpressionValue(method = "isPushable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isAlive()Z"))
	private boolean version$moveDying(final boolean alive) {
		return alive || this.version$pushesLikeOld() && !((LivingEntity) (Object) this).isRemoved();
	}

	@ModifyExpressionValue(method = "isPushable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;onClimbable()Z"))
	private boolean version$moveOnLadders(final boolean climbing) {
		return climbing && !this.version$pushesLikeOld();
	}

	@Unique
	private boolean version$pushesLikeOld() {
		return VersionRules.is(Features.ENTITY_PUSH, GameVersion.V1_8_9, (LivingEntity) (Object) this);
	}
}
