package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test only: runs the view bobbing on a given camera state, to read the transformation it applies. */
@Mixin(GameRenderer.class)
public interface GameRendererInvoker {
	@Invoker("bobView")
	void versionTest$bobView(CameraRenderState cameraState, PoseStack poseStack);
}
