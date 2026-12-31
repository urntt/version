package com.urntt.version.client.mixin.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.extract.LevelExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#WATER_OVERLAY}: the water in front of the camera, which is otherwise the same in both versions. */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
	private static final float OPACITY_1_8_9 = 0.5F;

	@ModifyArg(method = "extractPlayerState", index = 0,
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/ARGB;colorFromFloat(FFFF)I"))
	private float version$waterOpacity(final float opacity) {
		return VersionRules.clientIs(Features.WATER_OVERLAY, GameVersion.V1_8_9) ? OPACITY_1_8_9 : opacity;
	}
}
