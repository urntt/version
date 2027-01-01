package com.urntt.version.client.mixin.light;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.urntt.version.client.light.OlderLightmap;
import com.urntt.version.feature.Features;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.ARGB;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#LIGHTMAP}: puts {@link OlderLightmap}'s colors into the texture that the game draws its own into. */
@Mixin(Lightmap.class)
public abstract class LightmapMixin {
	@Shadow
	@Final
	private GpuTexture texture;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void version$writeColors(final LightmapRenderState state, final CallbackInfo info) {
		int[] colors = state.getData(OlderLightmap.COLORS);
		if (!state.needsUpdate || colors == null) {
			return;
		}
		try (MemoryStack stack = MemoryStack.stackPush()) {
			ByteBuffer pixels = stack.malloc(colors.length * Integer.BYTES);
			for (int color : colors) {
				pixels.put((byte) ARGB.red(color)).put((byte) ARGB.green(color)).put((byte) ARGB.blue(color)).put((byte) ARGB.alpha(color));
			}
			RenderSystem.getDevice().createCommandEncoder().writeToTexture(this.texture, pixels.flip(), 0, 0, 0, 0, OlderLightmap.LEVELS, OlderLightmap.LEVELS);
		}
		info.cancel();
	}
}
