package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.urntt.version.client.animation.LegacyItemEntities;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemEntityRenderer;
import net.minecraft.client.renderer.entity.state.ItemClusterRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws dropped items as the older versions did; see {@link LegacyItemEntities}. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {
	@Unique
	private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;"
			+ "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
			+ "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/client/renderer/entity/state/ItemEntityRenderState;F)V",
			at = @At("TAIL"))
	private void version$extract(final ItemEntity entity, final ItemEntityRenderState state, final float partialTicks,
			final CallbackInfo info) {
		LegacyItemEntities.extract(state, entity.getItem().getCount());
	}

	@WrapOperation(method = SUBMIT, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private void version$height(final PoseStack poseStack, final float x, final float y, final float z,
			final Operation<Void> original, @Local(argsOnly = true) final ItemEntityRenderState state) {
		original.call(poseStack, x, LegacyItemEntities.height(state, y), z);
	}

	@WrapOperation(method = SUBMIT,
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotate(Lcom/mojang/math/Axis;F)V"))
	private void version$spin(final PoseStack poseStack, final Axis axis, final float angle, final Operation<Void> original,
			@Local(argsOnly = true) final ItemEntityRenderState state) {
		if (!LegacyItemEntities.facesPlayer(state)) {
			original.call(poseStack, axis, angle);
		}
	}

	@WrapOperation(method = SUBMIT, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/ItemEntityRenderer;submitMultipleFromCount(Lcom/mojang/blaze3d/vertex/PoseStack;"
					+ "Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/ItemClusterRenderState;"
					+ "Lnet/minecraft/util/RandomSource;Lnet/minecraft/world/phys/AABB;)V"))
	private void version$copies(final PoseStack poseStack, final SubmitNodeCollector collector, final int light,
			final ItemClusterRenderState cluster, final RandomSource random, final AABB box, final Operation<Void> original,
			@Local(argsOnly = true) final ItemEntityRenderState state, @Local(argsOnly = true) final CameraRenderState camera) {
		if (!LegacyItemEntities.submitCopies(state, poseStack, collector, camera, random)) {
			original.call(poseStack, collector, light, cluster, random, box);
		}
	}
}
