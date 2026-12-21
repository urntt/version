package com.urntt.version.client.mixin.blockentity;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.VersionRules;
import com.urntt.version.client.blockentity.LegacyEndPortal;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.TheEndPortalRenderer;
import net.minecraft.client.renderer.blockentity.state.EndPortalRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#END_PORTAL}: vanilla draws the portal's top and bottom with a shader that lays the end sky and the
 * portal's layers out on the screen, so they keep their place however the camera moves ({@code TheEndPortalRenderer},
 * {@code RenderTypes.endPortal}). 1.8.9 drew sixteen layers on the top only, textured as if they lay below it
 * ({@link LegacyEndPortal}). The end gateway, which did not exist in 1.8.9, keeps its own renderer.
 */
@Mixin(TheEndPortalRenderer.class)
public abstract class TheEndPortalRendererMixin {
	@WrapMethod(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/EndPortalRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V")
	private void version$legacySurface(final EndPortalRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final CameraRenderState camera, final Operation<Void> original) {
		if (VersionRules.clientIs(Features.END_PORTAL, GameVersion.V1_8_9)) {
			LegacyEndPortal.submit(state.blockPos, camera, poseStack, submitNodeCollector);
		} else {
			original.call(state, poseStack, submitNodeCollector, camera);
		}
	}
}
