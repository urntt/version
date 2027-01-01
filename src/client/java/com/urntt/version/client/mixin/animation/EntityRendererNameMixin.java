package com.urntt.version.client.mixin.animation;

import com.urntt.version.client.animation.OlderNameTags;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#NAME_TAGS}, see {@link OlderNameTags}: where names are. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererNameMixin<T extends Entity, S extends EntityRenderState> {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void version$lower(final T entity, final S state, final float partialTicks, final CallbackInfo info) {
		OlderNameTags.change(entity, state, partialTicks);
	}

	@ModifyArg(method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
			index = 1, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private float version$raiseAboveScore(final float height) {
		return OlderNameTags.areChosen() ? OlderNameTags.LINE : height;
	}
}
