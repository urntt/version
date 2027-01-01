package com.urntt.version.gametest.mixin;

import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the colors of light, and how much a boss darkens the world. */
@Mixin(GameRenderer.class)
public interface GameRendererAccessor {
	@Accessor("lightmap")
	Lightmap versionTest$getLightmap();

	@Accessor("lightmapRenderStateExtractor")
	LightmapRenderStateExtractor versionTest$getLightmapRenderStateExtractor();

	@Accessor("bossOverlayWorldDarkening")
	void versionTest$setBossDarkening(float darkening);

	@Accessor("bossOverlayWorldDarkeningO")
	void versionTest$setPreviousBossDarkening(float darkening);
}
