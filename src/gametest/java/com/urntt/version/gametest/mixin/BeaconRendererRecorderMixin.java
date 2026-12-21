package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.BlockEntityPoses;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records each beam section's arguments and the turn its inner beam is drawn with. */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererRecorderMixin {
	@Unique
	private static Matrix4f versionTest$beforeTurn = new Matrix4f();

	@Inject(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V",
			at = @At("HEAD"))
	private static void versionTest$beamStarted(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final Identifier beamLocation, final float scale, final float animationTime, final int beamStart, final int height,
			final int color, final float solidBeamRadius, final float beamGlowRadius, final CallbackInfo info) {
		BlockEntityPoses.beamStarted(animationTime, Minecraft.getInstance().level.getGameTime(), scale, solidBeamRadius,
				beamGlowRadius, beamStart, height);
	}

	@Inject(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V"))
	private static void versionTest$beforeTurn(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final Identifier beamLocation, final float scale, final float animationTime, final int beamStart, final int height,
			final int color, final float solidBeamRadius, final float beamGlowRadius, final CallbackInfo info) {
		versionTest$beforeTurn = new Matrix4f(poseStack.last().pose());
	}

	@Inject(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V",
					shift = At.Shift.AFTER))
	private static void versionTest$afterTurn(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final Identifier beamLocation, final float scale, final float animationTime, final int beamStart, final int height,
			final int color, final float solidBeamRadius, final float beamGlowRadius, final CallbackInfo info) {
		BlockEntityPoses.beamTurned(versionTest$beforeTurn, poseStack.last().pose());
	}
}
