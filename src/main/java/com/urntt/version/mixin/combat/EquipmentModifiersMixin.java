package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#WEAPONS}: when an entity takes a weapon in hand, its attack damage modifier goes on the entity's
 * attributes ({@code LivingEntity.collectEquipmentChanges}). With 1.8.9, the weapons 1.8.9 had add their 1.8.9 damage
 * instead ({@link LegacyDamage#withWeaponDamage1_8_9}), with the same modifier id, so that taking them out of the hand
 * removes it as usual. It applies to players and mobs alike, from the next time they take the weapon in hand; the
 * client's {@code ItemStackTooltipMixin} writes the same damage in tooltips.
 */
@Mixin(LivingEntity.class)
public abstract class EquipmentModifiersMixin {
	@WrapOperation(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V"))
	private void version$weaponDamage(final ItemStack stack, final EquipmentSlot slot,
			final BiConsumer<Holder<Attribute>, AttributeModifier> consumer, final Operation<Void> original) {
		if (!VersionRules.is(Features.WEAPONS, GameVersion.V1_8_9, (LivingEntity) (Object) this)) {
			original.call(stack, slot, consumer);
			return;
		}
		original.call(stack, slot, (BiConsumer<Holder<Attribute>, AttributeModifier>) (attribute, modifier) ->
				consumer.accept(attribute, LegacyDamage.withWeaponDamage1_8_9(stack, modifier)));
	}
}
