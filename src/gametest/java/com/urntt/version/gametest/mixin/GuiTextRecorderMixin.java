package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.TextRecorder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: records the texts the HUD and screens draw, with where. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiTextRecorderMixin {
	@Inject(method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V", at = @At("HEAD"))
	private void versionTest$recordText(final Font font, final FormattedCharSequence text, final int x, final int y,
			final int color, final boolean dropShadow, final CallbackInfo info) {
		TextRecorder.record(text, x, y, color, dropShadow);
	}
}
