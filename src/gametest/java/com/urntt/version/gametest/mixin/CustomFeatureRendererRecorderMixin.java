package com.urntt.version.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.urntt.version.gametest.PortalSurfaces;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.feature.CustomFeatureRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Test only: records the vertices of end portal surfaces where custom geometry is written into its buffers. */
@Mixin(CustomFeatureRenderer.class)
public abstract class CustomFeatureRendererRecorderMixin {
	@WrapOperation(method = "buildGroup", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/SubmitNodeCollector$CustomGeometryRenderer;render(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;)V"))
	private void versionTest$recordPortalSurface(final SubmitNodeCollector.CustomGeometryRenderer renderer,
			final PoseStack.Pose pose, final VertexConsumer builder, final Operation<Void> original,
			@Local final CustomFeatureRenderer.Submit submit) {
		if (!PortalSurfaces.records(submit.renderType())) {
			original.call(renderer, pose, builder);
			return;
		}
		PortalSurfaces.Recorder recorder = new PortalSurfaces.Recorder(builder);
		original.call(renderer, pose, recorder);
		recorder.finish();
		PortalSurfaces.drawn(submit.renderType(), recorder);
	}
}
