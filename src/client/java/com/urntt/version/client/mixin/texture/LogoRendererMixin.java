package com.urntt.version.client.mixin.texture;

import com.urntt.version.client.VersionClient;
import com.urntt.version.feature.Features;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#SCREEN_TEXTURES}: 1.8.9's title is wider, has two halves, and no edition below it. */
@Mixin(LogoRenderer.class)
public abstract class LogoRendererMixin {
	@Unique
	private static final int WIDTH = 274;
	@Unique
	private static final int HALF = 155;
	@Unique
	private static final int HEIGHT = 44;
	/** Where the right half starts in the texture, which is a square. */
	@Unique
	private static final int SECOND_ROW = 45;
	@Unique
	private static final int TEXTURE = 256;

	@Shadow
	@Final
	private boolean showEasterEgg;
	@Shadow
	@Final
	private boolean keepLogoThroughFade;

	@Inject(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IFI)V", at = @At("HEAD"), cancellable = true)
	private void version$drawLegacyLogo(final GuiGraphicsExtractor graphics, final int width, final float alpha, final int heightOffset,
			final CallbackInfo ci) {
		if (this.showEasterEgg || !VersionClient.textures().isShown(LogoRenderer.MINECRAFT_LOGO)) {
			return;
		}
		int color = ARGB.white(this.keepLogoThroughFade ? 1.0F : alpha);
		int x = width / 2 - WIDTH / 2;
		graphics.blit(GuiPipeline.TEXTURED, LogoRenderer.MINECRAFT_LOGO, x, heightOffset, 0.0F, 0.0F, HALF, HEIGHT, TEXTURE, TEXTURE, color);
		graphics.blit(GuiPipeline.TEXTURED, LogoRenderer.MINECRAFT_LOGO, x + HALF, heightOffset, 0.0F, SECOND_ROW, HALF, HEIGHT, TEXTURE, TEXTURE,
				color);
		ci.cancel();
	}
}
