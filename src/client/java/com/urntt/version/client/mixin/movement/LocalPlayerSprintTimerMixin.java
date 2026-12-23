package com.urntt.version.client.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.SprintTimer;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#SPRINT_LIMIT}: 1.8.9 ({@code ClientPlayerEntity.tickMovement}) stopped a sprint 600 ticks after it
 * started, before it read the keys, so a held sprint key started the next one in the same tick. Swimming, which 1.8.9 did
 * not have, takes no time off. {@link LivingEntitySprintMixin} sets the time.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSprintTimerMixin implements SprintTimer {
	@Unique
	private int version$sprintTicksLeft;

	@Override
	public int version$sprintTicksLeft() {
		return this.version$sprintTicksLeft;
	}

	@Override
	public void version$setSprintTicksLeft(final int ticks) {
		this.version$sprintTicksLeft = ticks;
	}

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void version$endLongSprint(final CallbackInfo info) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		if (this.version$sprintTicksLeft == 0 || player.isSwimming()) {
			return;
		}
		this.version$sprintTicksLeft--;
		if (this.version$sprintTicksLeft == 0 && VersionRules.clientIs(Features.SPRINT_LIMIT, GameVersion.V1_8_9)) {
			player.setSprinting(false);
		}
	}
}
