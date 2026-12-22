package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.client.camera.LegacyCinematicCamera;
import com.urntt.version.client.mouse.LegacyMouse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.SmoothDouble;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The movement side of {@link LegacyMouse}. While the mouse is grabbed, vanilla adds up the movement SDL's move events
 * report; during 1.8.9's grab the events are ignored, and each frame takes the cursor's movement right before it turns
 * the player. If the feature changes while the mouse is grabbed, it grabs the mouse again the other way. The system
 * scale hint follows its feature every frame.
 *
 * <p>It also turns the view with {@link LegacyCinematicCamera} instead of vanilla's smoothing while the cinematic
 * camera follows 1.8.9.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	private double accumulatedDX;
	@Shadow
	private double accumulatedDY;
	@Shadow
	private boolean mouseGrabbed;

	@Shadow
	public abstract void refreshMouseState();

	@WrapMethod(method = "onMove")
	private void version$ignoreMoveEvents(final long handle, final double xpos, final double ypos, final double xrel,
			final double yrel, final Operation<Void> original) {
		if (!this.version$hasLegacyGrab()) {
			original.call(handle, xpos, ypos, xrel, yrel);
		}
	}

	@Inject(method = "handleAccumulatedMovement", at = @At("HEAD"))
	private void version$readCursor(final CallbackInfo info) {
		if (this.version$hasLegacyGrab()) {
			LegacyMouse.Point movement = LegacyMouse.takeMovement(this.minecraft.getWindow());
			this.accumulatedDX += movement.x();
			this.accumulatedDY += movement.y();
		}
	}

	@Inject(method = "handleAccumulatedMovement", at = @At("TAIL"))
	private void version$followFeatures(final CallbackInfo info) {
		LegacyMouse.applySystemScale();
		if (this.mouseGrabbed && LegacyMouse.wantsGrab(this.minecraft.getWindow()) != LegacyMouse.isGrabbed()) {
			this.refreshMouseState();
		}
	}

	@Unique
	private boolean version$hasLegacyGrab() {
		return this.mouseGrabbed && LegacyMouse.isGrabbed();
	}

	@Inject(method = "turnPlayer", at = @At("HEAD"))
	private void version$startCinematicFrame(final double frameTime, final CallbackInfo info) {
		if (LegacyCinematicCamera.applies(this.minecraft)) {
			LegacyCinematicCamera.startFrame(this.minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		}
	}

	@WrapOperation(method = "turnPlayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/SmoothDouble;getNewDeltaValue(DD)D", ordinal = 0))
	private double version$cinematicTurnX(final SmoothDouble smooth, final double turn, final double time,
			final Operation<Double> original) {
		return LegacyCinematicCamera.applies(this.minecraft) ? LegacyCinematicCamera.turnX(turn) : original.call(smooth, turn, time);
	}

	@WrapOperation(method = "turnPlayer",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/SmoothDouble;getNewDeltaValue(DD)D", ordinal = 1))
	private double version$cinematicTurnY(final SmoothDouble smooth, final double turn, final double time,
			final Operation<Double> original) {
		return LegacyCinematicCamera.applies(this.minecraft) ? LegacyCinematicCamera.turnY(turn) : original.call(smooth, turn, time);
	}
}
