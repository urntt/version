package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.Window;
import com.urntt.version.client.camera.LegacyCinematicCamera;
import com.urntt.version.client.mouse.LegacyMouse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.SmoothDouble;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The movement side of {@link LegacyMouse}. While the mouse is grabbed, vanilla adds up the relative movement SDL
 * reports; during 1.8.9's grab it adds up the changes of the cursor's position instead, as it does while the mouse is
 * free, and after each frame's turn it moves the cursor back to the window's center. If the feature changes while the
 * mouse is grabbed, it grabs the mouse again the other way. The system scale hint follows its feature every frame.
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
	private double xpos;
	@Shadow
	private double ypos;
	@Shadow
	private boolean mouseGrabbed;

	@Shadow
	public abstract void refreshMouseState();

	@ModifyExpressionValue(method = "onMove",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/MouseHandler;mouseGrabbed:Z", ordinal = 0))
	private boolean version$cursorDeltas(final boolean grabbed) {
		return grabbed && !LegacyMouse.isWarping();
	}

	@Inject(method = "handleAccumulatedMovement", at = @At("TAIL"))
	private void version$afterTurn(final CallbackInfo info) {
		LegacyMouse.applySystemScale();
		if (!this.mouseGrabbed) {
			return;
		}
		if (LegacyMouse.wantsWarping() != LegacyMouse.isWarping()) {
			this.refreshMouseState();
		}
		if (LegacyMouse.isWarping()) {
			Window window = this.minecraft.getWindow();
			this.xpos = window.getScreenWidth() / 2.0;
			this.ypos = window.getScreenHeight() / 2.0;
			LegacyMouse.recenter(window.handle(), this.xpos, this.ypos);
		}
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
