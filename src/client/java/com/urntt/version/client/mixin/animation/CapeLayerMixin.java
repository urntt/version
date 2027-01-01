package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#CAPE}: 1.8.9's capes hung at the same place with a chestplate, and cut into it. */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
	@ModifyExpressionValue(method = "submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/AvatarRenderState;FF)V",
			at = @At(value = "INVOKE", ordinal = 1,
					target = "Lnet/minecraft/client/renderer/entity/layers/CapeLayer;hasLayer(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;)Z"))
	private boolean version$makeRoom(final boolean hasChestplate) {
		return hasChestplate && VersionRules.client(Features.CAPE) == GameVersion.CURRENT;
	}
}
