package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.BlockEntityPoses;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.SpawnerRenderer;
import net.minecraft.client.renderer.blockentity.state.SpawnerRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: marks where a spawner is drawn, so that the entity it draws can be told apart. */
@Mixin(SpawnerRenderer.class)
public abstract class SpawnerRendererRecorderMixin {
	@Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SpawnerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At("HEAD"))
	private void versionTest$spawnerStarted(final SpawnerRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final CameraRenderState camera, final CallbackInfo info) {
		BlockEntityPoses.spawnerStarted(poseStack.last().pose());
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/blockentity/state/SpawnerRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
			at = @At("RETURN"))
	private void versionTest$spawnerEnded(final SpawnerRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector submitNodeCollector, final CameraRenderState camera, final CallbackInfo info) {
		BlockEntityPoses.spawnerEnded();
	}
}
