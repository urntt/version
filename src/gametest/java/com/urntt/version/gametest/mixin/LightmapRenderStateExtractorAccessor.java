package com.urntt.version.gametest.mixin;

import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: how much brighter than usual torches are, and that the colors of light must be worked out again. */
@Mixin(LightmapRenderStateExtractor.class)
public interface LightmapRenderStateExtractorAccessor {
	@Accessor("blockLightFlicker")
	void versionTest$setFlicker(float flicker);

	@Accessor("needsUpdate")
	void versionTest$setNeedsUpdate(boolean needsUpdate);
}
