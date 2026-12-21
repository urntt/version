package com.urntt.version.client.mixin.camera;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.urntt.version.VersionRules;
import com.urntt.version.client.camera.CameraPitchHolder;
import com.urntt.version.client.camera.LegacyCinematicCamera;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BOB_PITCH}: 1.8.9's {@code GameRenderer.bobView} ended by turning the view about the X axis by the
 * player's camera pitch ({@link CameraPitchHolder}); vanilla's has no such step. It applies wherever vanilla bobs the
 * view, for the world and for the hand, and only while view bobbing is on, as in 1.8.9.
 *
 * <p>Each tick also sets the rates of {@link LegacyCinematicCamera}, as 1.8.9's {@code GameRenderer.tick} did.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@Inject(method = "bobView", at = @At("TAIL"))
	private void version$bobPitch(final CameraRenderState cameraState, final PoseStack poseStack, final CallbackInfo info) {
		if (cameraState.entityRenderState.isPlayer && VersionRules.clientIs(Features.BOB_PITCH, GameVersion.V1_8_9)
				&& Minecraft.getInstance().getCameraEntity() instanceof CameraPitchHolder holder) {
			poseStack.rotateDegrees(Axis.XP, holder.version$cameraPitch(cameraState.cameraEntityPartialTicks));
		}
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void version$tickCinematicCamera(final CallbackInfo info) {
		LegacyCinematicCamera.tick(Minecraft.getInstance());
	}
}
