package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.HeldItemPoses;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Test only: records where an entity's hand is, right after the model moved the pose to it, and where its held item
 * is then drawn from, before the item's own transform.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerRecorderMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/model/ArmedModel;translateToHand", shift = At.Shift.AFTER))
	private void versionTest$recordHand(final ArmedEntityRenderState state, final ItemStackRenderState item,
			final ItemStack itemStack, final HumanoidArm arm, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final int lightCoords, final CallbackInfo info) {
		HeldItemPoses.hand(state, arm, poseStack.last().pose(), ((ItemInHandLayer<?, ?>) (Object) this).getParentModel());
	}

	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit"))
	private void versionTest$recordItem(final ArmedEntityRenderState state, final ItemStackRenderState item,
			final ItemStack itemStack, final HumanoidArm arm, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final int lightCoords, final CallbackInfo info) {
		HeldItemPoses.item(state, arm, poseStack.last().pose());
	}
}
