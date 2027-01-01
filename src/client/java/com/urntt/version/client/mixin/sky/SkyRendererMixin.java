package com.urntt.version.client.mixin.sky;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.urntt.version.client.sky.OlderSky;
import com.urntt.version.feature.Features;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SKY_BELOW}, see {@link OlderSky}: the current release covers what is below the horizon with the fog's color. */
@Mixin(SkyRenderer.class)
public abstract class SkyRendererMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void version$findHorizon(final ClientLevel level, final float partialTicks, final Camera camera, final SkyRenderState state, final CallbackInfo info) {
		state.setData(OlderSky.BELOW, OlderSky.below(level, camera, partialTicks));
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/SkyRenderer;renderSkyOccluder(Lcom/mojang/renderpearl/api/commands/RenderPass;Lorg/joml/Vector4f;)V"))
	private void version$drawBelow(final SkyRenderer renderer, final RenderPass renderPass, final Vector4f fogColor, final Operation<Void> original,
			@Local(argsOnly = true) final SkyRenderState state) {
		OlderSky.Below below = state.getData(OlderSky.BELOW);
		if (below == null) {
			original.call(renderer, renderPass, fogColor);
		} else {
			OlderSky.draw(below, state.skyColor, renderPass);
		}
	}
}
