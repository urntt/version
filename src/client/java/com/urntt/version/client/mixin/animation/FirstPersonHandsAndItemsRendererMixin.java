package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Set;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.SwingAnimationType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SWING_WHILE_USING}: while the player uses an item, vanilla draws the item in its use pose without
 * the swing, as 1.8.9 did ({@code HeldItemRenderer.renderFirstPersonItem} passes a swing of 0). 1.7.10 turned the
 * item by the swing's rotations all the same and left out only its shift ({@code ItemInHandRenderer.renderHand}), so a
 * sword swung in its blocking pose. The swing's rotations are added right after the arm's position, where 1.7.10 had
 * them, for the uses 1.7.10 had: eating, drinking, blocking, and drawing a bow.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
	private static final Set<ItemUseAnimation> USES_1_7_10 = Set.of(ItemUseAnimation.EAT, ItemUseAnimation.DRINK,
			ItemUseAnimation.BLOCK, ItemUseAnimation.BOW);

	@Shadow
	private void applyItemArmAttackTransform(final PoseStack poseStack, final HumanoidArm arm, final float attackValue) {
		throw new AssertionError("shadowed");
	}

	@WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/FirstPersonHandsAndItemsRenderer;applyItemArmTransform(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/world/entity/HumanoidArm;F)V"))
	private void version$swingWhileUsing(final FirstPersonHandsAndItemsRenderer renderer, final PoseStack poseStack,
			final HumanoidArm arm, final float inverseArmHeight, final Operation<Void> original,
			@Local(argsOnly = true) final PlayerRenderState playerState,
			@Local(argsOnly = true) final FirstPersonHandsAndItemsRenderState state,
			@Local(argsOnly = true) final InteractionHand hand, @Local(argsOnly = true, ordinal = 2) final float attack,
			@Local(argsOnly = true) final ItemStack itemStack) {
		original.call(renderer, poseStack, arm, inverseArmHeight);
		AvatarRenderState avatar = playerState.avatarRenderState;
		if (avatar != null && avatar.isUsingItem && state.useItemRemainingTicks > 0 && avatar.useItemHand == hand
				&& USES_1_7_10.contains(itemStack.getUseAnimation()) && avatar.currentSwing != null
				&& avatar.currentSwing.animation().type() == SwingAnimationType.WHACK
				&& VersionRules.clientIs(Features.SWING_WHILE_USING, GameVersion.V1_7_10)) {
			this.applyItemArmAttackTransform(poseStack, arm, attack);
		}
	}
}
