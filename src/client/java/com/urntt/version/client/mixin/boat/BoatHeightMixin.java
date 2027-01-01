package com.urntt.version.client.mixin.boat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.entity.AbstractBoatRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BOATS}: 1.8.9 ({@code BoatEntityRenderer}) draws the sides of a boat 0.125 blocks lower, because its boats swim higher. */
@Mixin(AbstractBoatRenderer.class)
public abstract class BoatHeightMixin {
	@ModifyExpressionValue(method = "submit", at = @At(value = "CONSTANT", args = "floatValue=0.375"))
	private float version$lower(final float height) {
		return VersionRules.clientIs(Features.BOATS, GameVersion.V1_8_9) ? 0.25F : height;
	}
}
