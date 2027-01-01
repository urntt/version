package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.LegacyEffectColors;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.color.item.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#POTION_COLORS}: the liquid in potions, and the tips of arrows. */
@Mixin(Potion.class)
public abstract class PotionTintMixin {
	@WrapOperation(method = "calculate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/alchemy/PotionContents;getColorOr(I)I"))
	private int version$color(final PotionContents contents, final int none, final Operation<Integer> original) {
		return VersionRules.clientIs(Features.POTION_COLORS, GameVersion.V1_8_9)
				? LegacyEffectColors.ofPotion(contents, none) : original.call(contents, none);
	}
}
