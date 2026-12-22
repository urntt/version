package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.animation.LegacyGlint;
import com.urntt.version.feature.Features;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#GLINT} on armor and other worn equipment: it is drawn as if it was not enchanted, and an older version's
 * two glint layers ({@link LegacyGlint}) are drawn over it at the end.
 */
@Mixin(EquipmentLayerRenderer.class)
public abstract class EquipmentLayerRendererMixin {
	@Unique
	private static final String RENDER_LAYERS = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I";

	@ModifyExpressionValue(method = RENDER_LAYERS, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
	private boolean version$withoutGlint(final boolean hasFoil, @Share("version$legacyGlint") final LocalBooleanRef legacyGlint) {
		legacyGlint.set(hasFoil && LegacyGlint.replacesArmor());
		return hasFoil && !legacyGlint.get();
	}

	@ModifyReturnValue(method = RENDER_LAYERS, at = @At("RETURN"))
	private <S> int version$addGlint(final int nextOrder, @Local(argsOnly = true) final Model<? super S> model,
			@Local(argsOnly = true) final S state, @Local(argsOnly = true) final PoseStack poseStack,
			@Local(argsOnly = true) final SubmitNodeCollector collector,
			@Local(argsOnly = true, ordinal = 0) final int lightCoords,
			@Share("version$legacyGlint") final LocalBooleanRef legacyGlint) {
		if (!legacyGlint.get()) {
			return nextOrder;
		}
		int order = nextOrder;
		for (RenderType layer : LegacyGlint.armorLayers()) {
			collector.order(order++).submitModel(model, state, poseStack, layer, lightCoords, OverlayTexture.NO_OVERLAY, -1,
					null, 0);
		}
		return order;
	}
}
