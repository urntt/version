package com.urntt.version.gametest.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.PortalSurfaces;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Test only: records which end portal block is drawn, the pose at its corner, and the camera, around the mod's own
 * wrapper, which skips the method's body in 1.8.9.
 */
@Mixin(TheEndPortalRenderer.class)
public abstract class TheEndPortalRendererRecorderMixin {
	@WrapMethod(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EndPortalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
	private void versionTest$recordPortal(final EndPortalRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final CameraRenderState camera, final Operation<Void> original) {
		PortalSurfaces.portalSubmitted(state.blockPos, poseStack.last().pose(), camera.pos, camera.orientation);
		original.call(state, poseStack, submitNodeCollector, camera);
	}
}
