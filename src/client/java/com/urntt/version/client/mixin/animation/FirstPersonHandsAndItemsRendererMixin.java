package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * {@link Features#SWING_WHILE_USING}: while the player uses an item, vanilla draws the item in its use pose without
 * the swing, as 1.8.9 did ({@code HeldItemRenderer.renderFirstPersonItem} passes a swing of 0). 1.7.10 turned the
 * item by the swing's rotations all the same and left out only its shift ({@code ItemInHandRenderer.renderHand}), so a
 * sword swung in its blocking pose. The swing's rotations are added right after the arm's position, where 1.7.10 had
 * them, for the uses 1.7.10 had: eating, drinking, blocking, and drawing a bow.
 *
 * <p>{@link Features#FIRST_PERSON_ITEMS}: vanilla stretches a bow as it is drawn along the depth of the arm's turned
 * frame, as 1.8.9 did ({@code HeldItemRenderer.method_0_3465}). 1.7.10 undid the turns it drew flat items with first,
 * so it stretched the bow another way.
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsAndItemsRendererMixin {
	private static final Set<ItemUseAnimation> USES_1_7_10 = Set.of(ItemUseAnimation.EAT, ItemUseAnimation.DRINK,
			ItemUseAnimation.BLOCK, ItemUseAnimation.BOW);
	/** The turns around Y and then Z that 1.7.10 drew every flat item with, in degrees. */
	private static final float FLAT_TURN_Y_1_7_10 = 50.0F;
	private static final float FLAT_TURN_Z_1_7_10 = 335.0F;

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

	/** The first scale after the bow's own place in the hand. */
	@WrapOperation(method = "submitArmWithItem", at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V", ordinal = 0),
			slice = @Slice(from = @At(value = "CONSTANT", args = "floatValue=0.18344387F")))
	private void version$stretchBow(final PoseStack poseStack, final float x, final float y, final float z,
			final Operation<Void> original, @Local(argsOnly = true) final PlayerRenderState playerState,
			@Local(argsOnly = true) final InteractionHand hand) {
		if (!VersionRules.clientIs(Features.FIRST_PERSON_ITEMS, GameVersion.V1_7_10) || playerState.avatarRenderState == null) {
			original.call(poseStack, x, y, z);
			return;
		}
		HumanoidArm mainArm = playerState.avatarRenderState.mainArm;
		HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? mainArm : mainArm.getOpposite();
		float side = arm == HumanoidArm.RIGHT ? 1.0F : -1.0F;
		poseStack.rotateDegrees(Axis.ZP, side * -FLAT_TURN_Z_1_7_10);
		poseStack.rotateDegrees(Axis.YP, side * -FLAT_TURN_Y_1_7_10);
		original.call(poseStack, x, y, z);
		poseStack.rotateDegrees(Axis.YP, side * FLAT_TURN_Y_1_7_10);
		poseStack.rotateDegrees(Axis.ZP, side * FLAT_TURN_Z_1_7_10);
	}
}
