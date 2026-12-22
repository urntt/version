package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyHudDetails;
import com.urntt.version.combat.LegacyDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.Consumer;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.TooltipDisplay;
import org.apache.commons.lang3.function.TriConsumer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#TOOLTIP_ATTRIBUTES}: an item's attribute lines in its tooltip are written as 1.8.9 wrote them
 * ({@code ItemStack.getTooltip}). {@link Features#WEAPONS}: with 1.8.9's weapon damage, the lines give that damage, in
 * either version's style. Tooltips are only built on the client, so this is a client mixin.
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

	@WrapOperation(method = "addAttributeTooltips", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlotGroup;Lorg/apache/commons/lang3/function/TriConsumer;)V"))
	private void version$weaponDamage(final ItemStack stack, final EquipmentSlotGroup slot,
			final TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display> consumer,
			final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.WEAPONS, GameVersion.V1_8_9)) {
			original.call(stack, slot, consumer);
			return;
		}
		original.call(stack, slot, (TriConsumer<Holder<Attribute>, AttributeModifier, ItemAttributeModifiers.Display>)
				(attribute, modifier, display) -> consumer.accept(attribute, LegacyDamage.withWeaponDamage1_8_9(stack, modifier),
						display));
	}
}
