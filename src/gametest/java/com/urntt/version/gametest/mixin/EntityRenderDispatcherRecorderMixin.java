package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.BlockEntityPoses;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records the pose an entity is drawn with while a spawner is drawn. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherRecorderMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lnet/minecraft/client/renderer/state/level/CameraRenderState;DDDLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V",
			at = @At("HEAD"))
	private void versionTest$entityDrawn(final EntityRenderState state, final CameraRenderState camera, final double x,
			final double y, final double z, final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final CallbackInfo info) {
		BlockEntityPoses.entityDrawn(poseStack.last().pose());
	}
}
