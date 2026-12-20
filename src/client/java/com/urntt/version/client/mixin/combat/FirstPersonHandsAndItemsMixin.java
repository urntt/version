package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#HAND_DIP}: the first-person main hand rises towards the cube of the attack strength, so it dips after
 * every swing. 1.8.9's ({@code HeldItemRenderer.updateHeldItems}) always rose towards full height while the item stayed
 * the same.
 */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class FirstPersonHandsAndItemsMixin {
	@ModifyExpressionValue(method = "tick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
	private float version$noDip(final float scale) {
		return VersionRules.clientIs(Features.HAND_DIP, GameVersion.V1_8_9) ? 1.0F : scale;
	}
}
