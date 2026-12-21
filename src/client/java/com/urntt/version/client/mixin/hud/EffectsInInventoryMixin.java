package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.client.hud.LegacyInventoryEffects;
import com.urntt.version.feature.Features;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#INVENTORY_EFFECTS}: the inventory's list of effects is drawn as 1.8.9 drew it, left of the
 * inventory; while it is, the screen counts as showing the effects, so the HUD leaves its icons out as vanilla does.
 */
@Mixin(EffectsInInventory.class)
public abstract class EffectsInInventoryMixin {
	@Shadow
	@Final
	private AbstractContainerScreen<?> screen;

	@WrapMethod(method = "extractRenderState")
	private void version$legacyEffectList(final GuiGraphicsExtractor graphics, final Operation<Void> original) {
		if (LegacyInventoryEffects.applies(this.screen)) {
			LegacyInventoryEffects.extract(graphics, this.screen);
		} else {
			original.call(graphics);
		}
	}

	@ModifyReturnValue(method = "canSeeEffects", at = @At("RETURN"))
	private boolean version$legacyEffectListSeen(final boolean seen) {
		return seen || LegacyInventoryEffects.applies(this.screen);
	}
}
