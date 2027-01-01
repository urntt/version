package com.urntt.version.client.mixin.animation;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.urntt.version.client.animation.FrontNames;
import com.urntt.version.feature.Features;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderPassLayouts;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#NAME_TAGS}: draws the names that nothing hides after what is seen through blocks. */
@Mixin(LevelRenderer.class)
public abstract class FrontNamesLevelMixin {
	@Inject(method = "executeSeeThrough", at = @At("RETURN"))
	private void version$drawFrontNames(final FeatureRenderDispatcher.PreparedFrame frame, final RenderTarget target, final CallbackInfo info) {
		FrontNames.Frame names = (FrontNames.Frame) frame;
		if (names.version$hasFrontNames()) {
			try (RenderPass renderPass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "version: names", RenderPassLayouts.COLOR_DEPTH,
					target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
				RenderSystem.bindDefaultUniforms(renderPass);
				names.version$executeFrontNames(renderPass);
			}
		}
	}
}
