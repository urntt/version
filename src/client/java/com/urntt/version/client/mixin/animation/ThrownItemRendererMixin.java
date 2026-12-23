package com.urntt.version.client.mixin.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.animation.LegacyItemEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Places thrown items and fireballs as 1.8.9 did; see {@link LegacyItemEntities}. */
@Mixin(ThrownItemRenderer.class)
public abstract class ThrownItemRendererMixin {
	/** Fireballs, the only ones drawn at another size, had a renderer of their own. */
	@Shadow
	@Final
	private float scale;

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/ThrownItemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;"
			+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lorg/joml/Quaternionfc;)V",
					shift = At.Shift.AFTER))
	private void version$place(final ThrownItemRenderState state, final PoseStack poseStack, final SubmitNodeCollector collector,
			final CameraRenderState camera, final CallbackInfo info) {
		if (this.scale == 1.0F) {
			LegacyItemEntities.placeThrown(state.item, poseStack);
		} else {
			LegacyItemEntities.placeFireball(state.item, poseStack);
		}
	}
}
