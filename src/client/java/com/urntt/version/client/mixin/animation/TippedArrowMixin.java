package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.client.animation.LegacyEffectColors;
import com.urntt.version.feature.Features;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#POTION_COLORS}: what trails behind tipped arrows. */
@Mixin(Arrow.class)
public abstract class TippedArrowMixin {
	@ModifyExpressionValue(method = {"makeParticle", "handleEntityEvent"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/arrow/Arrow;getColor()I"))
	private int version$color(final int color) {
		return color == -1 ? color : LegacyEffectColors.shown(color);
	}
}
