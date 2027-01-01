package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#POTION_GLINT}: potions with an effect glinted until 1.19.3 ({@code PotionItem.hasEnchantmentGlint}). */
@Mixin(ItemStack.class)
public abstract class PotionGlintMixin {
	@ModifyReturnValue(method = "hasFoil", at = @At("RETURN"))
	private boolean version$glint(final boolean hasFoil) {
		ItemStack stack = (ItemStack) (Object) this;
		return hasFoil || stack.getItem() instanceof PotionItem && VersionRules.clientIs(Features.POTION_GLINT, GameVersion.V1_8_9)
				&& !stack.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)
				&& stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).hasEffects();
	}
}
