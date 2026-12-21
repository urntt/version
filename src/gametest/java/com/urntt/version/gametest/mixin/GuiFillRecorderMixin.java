package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.FillRecorder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records the plain rectangles the GUI fills, with their color. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiFillRecorderMixin {
	@Inject(method = "fill(Lnet/minecraft/client/gui/GuiPipeline;IIIII)V", at = @At("HEAD"))
	private void versionTest$recordFill(final GuiPipeline pipeline, final int x0, final int y0, final int x1, final int y1,
			final int color, final CallbackInfo info) {
		FillRecorder.record(x0, y0, x1, y1, color);
	}
}
