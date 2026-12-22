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
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SNEAK_HELD_ITEM} and the slim arms of {@link Features#THIRD_PERSON_ITEMS}: after the current game
 * moves a held item from the hand into its frame, 1.8.9's offset from the hand is added, and the turn of 1.7.10's sword
 * while it blocks.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
	@WrapOperation(method = "submitArmWithItem",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private void version$legacyHandOffset(final PoseStack poseStack, final float x, final float y, final float z,
			final Operation<Void> original, @Local(argsOnly = true) final ArmedEntityRenderState state,
			@Local(argsOnly = true) final HumanoidArm arm, @Local(argsOnly = true) final ItemStack itemStack) {
		original.call(poseStack, x, y, z);
		Vector3f offset = LegacyHeldItems.handOffset(((ItemInHandLayer<?, ?>) (Object) this).getParentModel(), state, arm);
		if (offset != null) {
			poseStack.translate(offset.x(), offset.y(), offset.z());
		}
		Matrix4f swordBlock = LegacyHeldItems.swordBlock(state, itemStack, arm);
		if (swordBlock != null) {
			poseStack.mulPose(swordBlock);
		}
	}
}
