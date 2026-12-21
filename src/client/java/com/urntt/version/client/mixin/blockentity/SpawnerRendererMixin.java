package com.urntt.version.client.mixin.blockentity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SPAWNER_MOB}: vanilla turns the mob in a spawner around a point 0.4 above the spawner's bottom, then
 * moves it down 0.2 and tilts it, at 0.53125 divided by its largest size when that is over a block
 * ({@code SpawnerRenderer.submitEntityInSpawner}). 1.8.9 tilted it first and then moved it down 0.4 along its tilted
 * axis, at 0.4375 for every mob ({@code MobSpawnerBlockEntityRenderer}). Only the plain spawner changes: trial spawners,
 * which share the code, did not exist in 1.8.9.
 */
@Mixin(SpawnerRenderer.class)
public abstract class SpawnerRendererMixin {
	private static final float PIVOT_HEIGHT = 0.4F;
	private static final float TILT = -30.0F;
	private static final float SCALE_1_8_9 = 0.4375F;

	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/blockentity/SpawnerRenderer;submitEntityInSpawner(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;FFLnet/minecraft/client/renderer/state/level/CameraRenderState;)V"))
	private void version$legacySpawnerMob(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final EntityRenderState displayEntity, final EntityRenderDispatcher entityRenderer, final float spin,
			final float scale, final CameraRenderState camera, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.SPAWNER_MOB, GameVersion.V1_8_9)) {
			original.call(poseStack, submitNodeCollector, displayEntity, entityRenderer, spin, scale, camera);
			return;
		}
		poseStack.pushPose();
		poseStack.translate(0.5F, PIVOT_HEIGHT, 0.5F);
		poseStack.rotateDegrees(Axis.YP, spin);
		poseStack.rotateDegrees(Axis.XP, TILT);
		poseStack.translate(0.0F, -PIVOT_HEIGHT, 0.0F);
		poseStack.scale(SCALE_1_8_9, SCALE_1_8_9, SCALE_1_8_9);
		entityRenderer.submit(displayEntity, camera, 0.0, 0.0, 0.0, poseStack, submitNodeCollector);
		poseStack.popPose();
	}
}
