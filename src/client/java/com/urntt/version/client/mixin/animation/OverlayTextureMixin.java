package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.ARGB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#HURT_TINT}: the current release tints hurt mobs and players through a small texture whose upper rows
 * are all red at 30%, and reads one of them. Another one gets 1.7.10's red ({@code LivingEntityRenderer.render}), which
 * is read instead while it is chosen. The tint follows the light at the mob in both versions.
 */
@Mixin(OverlayTexture.class)
public abstract class OverlayTextureMixin {
	/** One of the red rows vanilla does not read. */
	@Unique
	private static final int ROW_1_7_10 = 0;
	/** 1.7.10's 40% of red. The texture's alpha is the part of the mob's own color that stays. */
	@Unique
	private static final int RED_1_7_10 = ARGB.colorFromFloat(0.6F, 1.0F, 0.0F, 0.0F);

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;setPixel(III)V"))
	private void version$addLegacyRow(final NativeImage pixels, final int x, final int y, final int pixel,
			final Operation<Void> original) {
		original.call(pixels, x, y, y == ROW_1_7_10 ? RED_1_7_10 : pixel);
	}

	@ModifyReturnValue(method = "v", at = @At("RETURN"))
	private static int version$legacyRow(final int row, final boolean hurtOverlay) {
		return hurtOverlay && VersionRules.clientIs(Features.HURT_TINT, GameVersion.V1_7_10) ? ROW_1_7_10 : row;
	}
}
