package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyHudDetails;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#DURABILITY_BAR}: a damaged item's durability bar is drawn with 1.8.9's colors. Other bars, such as a
 * bundle's, keep theirs, as 1.8.9 had only durability bars.
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class ItemBarMixin {
	@WrapMethod(method = "itemBar")
	private void version$legacyDurabilityBar(final ItemStack stack, final int x, final int y, final Operation<Void> original) {
		if (stack.isDamageableItem() && stack.isDamaged() && VersionRules.clientIs(Features.DURABILITY_BAR, GameVersion.V1_8_9)) {
			LegacyHudDetails.durabilityBar((GuiGraphicsExtractor) (Object) this, stack, x, y);
		} else {
			original.call(stack, x, y);
		}
	}
}
