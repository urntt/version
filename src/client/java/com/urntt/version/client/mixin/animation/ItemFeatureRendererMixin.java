package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.client.animation.LegacyGlint;
import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#GLINT} on items: they are drawn without the glint that is part of their shader, and an older version's
 * two layers are drawn over them ({@link LegacyGlint}) once every item of the group is there, because the glint only
 * covers what already has a depth.
 */
@Mixin(ItemFeatureRenderer.class)
public abstract class ItemFeatureRendererMixin extends RenderTypeFeatureRenderer<ItemFeatureRenderer.Submit> {
	@ModifyExpressionValue(method = "prepareMainSubmit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/feature/ItemFeatureRenderer$Submit;foilType()Lnet/minecraft/client/renderer/item/ItemStackRenderState$FoilType;"))
	private ItemStackRenderState.FoilType version$withoutGlint(final ItemStackRenderState.FoilType foilType,
			@Local(argsOnly = true) final ItemFeatureRenderer.Submit submit) {
		return LegacyGlint.replaces(submit) ? ItemStackRenderState.FoilType.NONE : foilType;
	}

	@Inject(method = "buildGroup", at = @At("TAIL"))
	private void version$addGlint(final FeatureFrameContext context, final List<ItemFeatureRenderer.Submit> submits,
			final CallbackInfo ci) {
		for (ItemFeatureRenderer.Submit submit : submits) {
			if (LegacyGlint.replaces(submit)) {
				LegacyGlint.add(submit, this::getVertexBuilder);
			}
		}
	}
}
