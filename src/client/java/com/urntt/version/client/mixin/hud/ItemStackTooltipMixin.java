package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyHudDetails;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.TooltipDisplay;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#TOOLTIP_ATTRIBUTES}: an item's attribute lines in its tooltip are written as 1.8.9 wrote them
 * ({@code ItemStack.getTooltip}). Tooltips are only built on the client, so this is a client mixin.
 */
@Mixin(ItemStack.class)
public abstract class ItemStackTooltipMixin {
	@WrapMethod(method = "addAttributeTooltips")
	private void version$legacyAttributeLines(final Consumer<Component> consumer, final TooltipDisplay display,
			final @Nullable Player player, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.TOOLTIP_ATTRIBUTES, GameVersion.V1_8_9)) {
			original.call(consumer, display, player);
		} else if (display.shows(DataComponents.ATTRIBUTE_MODIFIERS)) {
			LegacyHudDetails.attributeLines((ItemStack) (Object) this, consumer, player);
		}
	}
}
