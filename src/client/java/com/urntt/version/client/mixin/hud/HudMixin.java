package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#HUD_EFFECTS}: 1.8.9's HUD drew no status effect icons ({@code InGameHud}); they came in 1.9.
 * {@link Features#OFFHAND_SLOT}: 1.8.9 had no offhand, so its hotbar had no slot for one; the offhand itself still
 * works, it is only not drawn.
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	@WrapMethod(method = "extractEffects")
	private void version$withoutEffectIcons(final GuiGraphicsExtractor graphics, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.HUD_EFFECTS, GameVersion.V1_8_9)) {
			original.call(graphics);
		}
	}

	@ModifyExpressionValue(method = "extractItemHotbar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack version$withoutOffhandSlot(final ItemStack offhand) {
		return VersionRules.clientIs(Features.OFFHAND_SLOT, GameVersion.V1_8_9) ? ItemStack.EMPTY : offhand;
	}
}
