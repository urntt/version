package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#THIRD_PERSON_ITEMS}, the arm of an entity that blocks with a sword: now it follows the head
 * ({@code HumanoidModel.poseBlockingArm}). In 1.8.9 it was turned in by 30 degrees whatever the head did
 * ({@code HumanoidModel.setupAnimation}), and in 1.7.10 not turned at all, because the sword was. Shields, which came later,
 * keep the current pose.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
	/** How far a blocking arm is raised in every version, in radians. */
	@Unique
	private static final float BLOCKING_RAISE = 0.9424779F;
	/** How far 1.8.9 turned a blocking arm in, in radians. */
	@Unique
	private static final float BLOCKING_TURN_1_8_9 = 0.5235988F;

	@WrapOperation(method = {"poseRightArm", "poseLeftArm"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/model/HumanoidModel;poseBlockingArm(Lnet/minecraft/client/model/geom/ModelPart;Z)V"))
	private void version$swordBlockingArm(final HumanoidModel<?> model, final ModelPart arm, final boolean right,
			final Operation<Void> original, @Local(argsOnly = true) final HumanoidRenderState state) {
		GameVersion version = VersionRules.client(Features.THIRD_PERSON_ITEMS);
		if (version == GameVersion.CURRENT
				|| !state.getUseItemStackForArm(right ? HumanoidArm.RIGHT : HumanoidArm.LEFT).is(ItemTags.SWORDS)) {
			original.call(model, arm, right);
			return;
		}
		arm.xRot = arm.xRot * 0.5F - BLOCKING_RAISE;
		float turn = version == GameVersion.V1_7_10 ? 0.0F : BLOCKING_TURN_1_8_9;
		arm.yRot = right ? -turn : turn;
	}
}
