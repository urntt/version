package com.urntt.version.client.mixin.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.animation.LegacyItemEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.FireworkEntityRenderer;
import net.minecraft.client.renderer.entity.state.FireworkRocketRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Places firework rockets as 1.8.9 did, except those of crossbows, which it did not have. */
@Mixin(FireworkEntityRenderer.class)
public abstract class FireworkEntityRendererMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/FireworkRocketRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lorg/joml/Quaternionfc;)V",
					shift = At.Shift.AFTER))
	private void version$place(final FireworkRocketRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector collector, final CameraRenderState camera, final CallbackInfo info) {
		if (!state.isShotAtAngle) {
			LegacyItemEntities.placeThrown(state.item, poseStack);
		}
	}
}
