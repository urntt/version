package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.FirstPersonPoses;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records the pose the first-person main hand's item is drawn from, and the swing it is drawn at. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonItemRecorderMixin {
	@Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit"))
	private void versionTest$recordItem(final PlayerRenderState playerState, final FirstPersonHandsAndItemsRenderState state,
			final float partialTicks, final float xRot, final InteractionHand hand, final float attack,
			final ItemStack itemStack, final float inverseArmHeight, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final int lightCoords, final CallbackInfo info) {
		if (hand == InteractionHand.MAIN_HAND) {
			FirstPersonPoses.record(attack, playerState.avatarRenderState != null && playerState.avatarRenderState.isUsingItem,
					poseStack.last().pose());
		}
	}
}
