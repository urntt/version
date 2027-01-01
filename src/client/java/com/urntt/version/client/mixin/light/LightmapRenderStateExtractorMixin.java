package com.urntt.version.client.mixin.light;

import com.urntt.version.client.light.OlderLightmap;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#LIGHTMAP}, see {@link OlderLightmap}: works the colors out once the game knows what they depend on. */
@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapRenderStateExtractorMixin {
	@Shadow
	@Final
	private GameRenderer renderer;
	@Shadow
	@Final
	private Minecraft minecraft;

	@Inject(method = "extract", at = @At("RETURN"))
	private void version$color(final LightmapRenderState state, final float partialTicks, final CallbackInfo info) {
		if (state.needsUpdate && this.minecraft.level != null && this.minecraft.player != null) {
			boolean hasLightning = ((ClientLevelInvoker) this.minecraft.level).version$getSkyFlashTime() > 0;
			state.setData(OlderLightmap.COLORS, OlderLightmap.colors(state, this.minecraft.level, hasLightning,
					OlderLightmap.sunAngle(this.renderer.mainCamera(), partialTicks)));
		}
	}
}
