package com.urntt.version.client.mixin.camera;

import com.urntt.version.client.camera.CameraPitchHolder;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps 1.8.9's camera pitch for {@link com.urntt.version.feature.Features#BOB_PITCH} (see {@link CameraPitchHolder}).
 * 1.8.9 kept the previous value at the start of the tick ({@code LivingEntity.tick}) and computed the new one after
 * the movement ({@code PlayerEntity.tickMovement}); {@code aiStep} covers both, as its start comes before the movement
 * and its end after it.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerCameraMixin implements CameraPitchHolder {
	/** How far the pitch moves towards its target each tick. */
	@Unique
	private static final float FOLLOW = 0.8F;

	@Unique
	private float version$cameraPitch;
	@Unique
	private float version$cameraPitchO;

	@Inject(method = "aiStep", at = @At("HEAD"))
	private void version$keepCameraPitch(final CallbackInfo info) {
		this.version$cameraPitchO = this.version$cameraPitch;
	}

	@Inject(method = "aiStep", at = @At("TAIL"))
	private void version$updateCameraPitch(final CallbackInfo info) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		// The same arithmetic as 1.8.9, which multiplied the double speed by a float 0.2.
		float target = (float) (Math.atan(-player.getDeltaMovement().y * 0.2F) * 15.0);
		if (player.onGround() || player.getHealth() <= 0.0F) {
			target = 0.0F;
		}
		this.version$cameraPitch += (target - this.version$cameraPitch) * FOLLOW;
	}

	@Override
	public float version$cameraPitch(final float partialTicks) {
		return Mth.lerp(partialTicks, this.version$cameraPitchO, this.version$cameraPitch);
	}
}
