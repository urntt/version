package com.urntt.version.gametest.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.gametest.VisualScenarios;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Test only: stops the clock of the current glint, so that a screenshot shows it at a known moment. */
@Mixin(TextureTransform.class)
public abstract class TextureTransformClockMixin {
	@ModifyExpressionValue(method = "setupGlintTexturing",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Util;getMillis()J"))
	private static long versionTest$glintClock(final long millis) {
		return VisualScenarios.glintClock(millis);
	}
}
