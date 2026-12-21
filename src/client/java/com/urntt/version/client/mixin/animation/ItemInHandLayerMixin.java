package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.animation.LegacyHeldItems;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SNEAK_HELD_ITEM} and the slim arms of {@link Features#THIRD_PERSON_ITEMS}: after the current game
 * moves a held item from the hand into its frame, 1.8.9's offset from the hand is added.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
	@WrapOperation(method = "submitArmWithItem",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private void version$legacyHandOffset(final PoseStack poseStack, final float x, final float y, final float z,
			final Operation<Void> original, @Local(argsOnly = true) final ArmedEntityRenderState state,
			@Local(argsOnly = true) final HumanoidArm arm) {
		original.call(poseStack, x, y, z);
		Vector3f offset = LegacyHeldItems.handOffset(((ItemInHandLayer<?, ?>) (Object) this).getParentModel(), state, arm);
		if (offset != null) {
			poseStack.translate(offset.x(), offset.y(), offset.z());
		}
	}
}
