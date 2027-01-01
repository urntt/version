package com.urntt.version.client.mixin.animation;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.urntt.version.client.animation.FrontNames;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#NAME_TAGS}: names of what is drawn outside of the world, such as in the inventory. */
@Mixin(FeatureRenderDispatcher.class)
public abstract class FrontNamesDispatcherMixin {
	@Inject(method = "renderAllFeatures", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSeeThrough(Lcom/mojang/renderpearl/api/commands/RenderPass;)V"))
	private static void version$drawFrontNames(final RenderPass renderPass, final FeatureRenderDispatcher.PreparedFrame frame, final CallbackInfo info) {
		((FrontNames.Frame) frame).version$executeFrontNames(renderPass);
	}
}
