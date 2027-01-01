package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.SpriteRecorder;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records every sprite the HUD and screens draw, whole or in part, with where and how large. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiSpriteRecorderMixin {
	@Inject(method = "blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V",
			at = @At("HEAD"))
	private void versionTest$recordSprite(final GuiPipeline pipeline, final Identifier location, final int x, final int y,
			final int width, final int height, final int color, final CallbackInfo info) {
		SpriteRecorder.record(location, x, y, width, height);
	}

	@Inject(method = "blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V",
			at = @At("HEAD"))
	private void versionTest$recordPart(final GuiPipeline pipeline, final Identifier location, final int spriteWidth, final int spriteHeight,
			final int textureX, final int textureY, final int x, final int y, final int width, final int height, final int color,
			final CallbackInfo info) {
		SpriteRecorder.recordPart(location, x, y, width, height);
	}

	@Inject(method = "innerBlit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIIFFFFI)V", at = @At("HEAD"))
	private void versionTest$recordTexture(final GuiPipeline pipeline, final Identifier location, final int x0, final int x1, final int y0,
			final int y1, final float u0, final float u1, final float v0, final float v1, final int color, final CallbackInfo info) {
		SpriteRecorder.recordTexture(location, x0, y0, x1, y1, u0, v0, u1, v1);
	}
}
