package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BOB_TIMING}, for the local player only: vanilla moves the view bobbing amount towards the speed at
 * the start of {@code aiStep}, before the tick's movement, so it follows the speed of the tick before. 1.8.9 did it
 * after the movement ({@code PlayerEntity.tickMovement}), with the speed the tick just set. Here the update moves to the
 * end of {@code aiStep}.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	@Shadow
	protected abstract void updateBob();

	@WrapOperation(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;updateBob()V"))
	private void version$bobAfterMoving(final AbstractClientPlayer player, final Operation<Void> original) {
		if (!this.version$bobsAfterMoving()) {
			original.call(player);
		}
	}

	@Inject(method = "aiStep", at = @At("TAIL"))
	private void version$bobWithNewSpeed(final CallbackInfo info) {
		if (this.version$bobsAfterMoving()) {
			this.updateBob();
		}
	}

	private boolean version$bobsAfterMoving() {
		return (Object) this instanceof LocalPlayer && VersionRules.clientIs(Features.BOB_TIMING, GameVersion.V1_8_9);
	}
}
