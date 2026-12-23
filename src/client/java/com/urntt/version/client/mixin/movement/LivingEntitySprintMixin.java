package com.urntt.version.client.mixin.movement;

import com.urntt.version.client.movement.SprintTimer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Starts and clears the local player's {@link SprintTimer}, as 1.8.9's {@code ClientPlayerEntity.setSprinting} did. */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySprintMixin {
	@Inject(method = "setSprinting", at = @At("HEAD"))
	private void version$timeSprint(final boolean sprinting, final CallbackInfo info) {
		if (this instanceof SprintTimer timer) {
			timer.version$setSprintTicksLeft(sprinting ? SprintTimer.LIMIT : 0);
		}
	}
}
