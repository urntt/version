package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.combat.LegacyDamage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jspecify.annotations.Nullable;

/**
 * Minecraft 1.8.9's durability bars and attribute lines in tooltips, for {@link Features#DURABILITY_BAR} and
 * {@link Features#TOOLTIP_ATTRIBUTES}. See {@code docs/behavior.md}.
 */
public final class LegacyHudDetails {
	private static final int BAR_WIDTH = 13;
	/** 1.8.9's dark track under the bar was a pixel shorter than the bar's black background. */
	private static final int TRACK_WIDTH = 12;
	private static final int BLACK = 0xFF000000;
	/** 1.8.9 wrote the numbers of attribute lines with up to three decimals ({@code ItemStack.MODIFIER_FORMAT}). */
	private static final DecimalFormat MODIFIER_FORMAT = new DecimalFormat("#.###", DecimalFormatSymbols.getInstance(Locale.ROOT));
	/** The attributes 1.8.9 had ({@code EntityAttributes}, {@code ZombieEntity}, {@code AbstractHorseEntity}). */
	private static final Set<Holder<Attribute>> ATTRIBUTES_1_8_9 = Set.of(Attributes.MAX_HEALTH, Attributes.FOLLOW_RANGE,
			Attributes.KNOCKBACK_RESISTANCE, Attributes.MOVEMENT_SPEED, Attributes.ATTACK_DAMAGE,
			Attributes.SPAWN_REINFORCEMENTS_CHANCE, Attributes.JUMP_STRENGTH);
	/** The attack damage 1.8.9's Sharpness added per level, which its tooltip counted ({@code DamageEnchantment}). */
	private static final double SHARPNESS_PER_LEVEL = 1.25;

	private LegacyHudDetails() {
	}

	/**
	 * Draws a damaged item's durability bar as 1.8.9 did ({@code ItemRenderer.renderGuiItemOverlay}): its color mixed
	 * from red to green by the share of durability left, in red and green, over a dark track 12 wide.
	 */
	public static void durabilityBar(final GuiGraphicsExtractor graphics, final ItemStack stack, final int x, final int y) {
		int left = x + 2;
		int top = y + 13;
		double damage = stack.getDamageValue();
		double maxDamage = stack.getMaxDamage();
		int width = (int) Math.round(BAR_WIDTH - damage * BAR_WIDTH / maxDamage);
		int health = (int) Math.round(255.0 - damage * 255.0 / maxDamage);
		graphics.fill(GuiPipeline.DEFAULT, left, top, left + BAR_WIDTH, top + 2, BLACK);
		graphics.fill(GuiPipeline.DEFAULT, left, top, left + TRACK_WIDTH, top + 1, ARGB.color(255, (255 - health) / 4, 64, 0));
		graphics.fill(GuiPipeline.DEFAULT, left, top, left + width, top + 1, ARGB.color(255, 255 - health, health, 0));
	}

	/**
	 * Adds an item's attribute modifiers to its tooltip as 1.8.9 did: one blank line, then a line for each modifier,
	 * "+N" in blue or "-N" in red, without a heading for the slot, the modifier's own amount without the attribute's
	 * base value, and the attack damage with Sharpness's 1.25 per level. Attributes that 1.8.9 did not have, such as the
	 * attack speed of weapons and the armor of armor, are left out.
	 */
	public static void attributeLines(final ItemStack stack, final Consumer<Component> consumer, final @Nullable Player player) {
		MutableBoolean first = new MutableBoolean(true);
		int sharpness = player == null ? 0 : player.level().registryAccess().lookup(Registries.ENCHANTMENT)
				.flatMap(enchantments -> enchantments.get(Enchantments.SHARPNESS))
				.map(holder -> EnchantmentHelper.getItemEnchantmentLevel(holder, stack)).orElse(0);
		boolean legacyDamage = VersionRules.clientIs(Features.WEAPONS, GameVersion.V1_8_9);
		for (EquipmentSlotGroup slot : EquipmentSlotGroup.values()) {
			stack.forEachModifier(slot, (attribute, modifier, display) -> {
				// A hoe's attack damage of 0 gets no line, and 1.8.9's hoes had no modifier, so not even a blank one.
				if (display == ItemAttributeModifiers.Display.hidden() || !ATTRIBUTES_1_8_9.contains(attribute)
						|| modifier.amount() == 0.0) {
					return;
				}
				if (first.isTrue()) {
					consumer.accept(CommonComponents.EMPTY);
					first.setFalse();
				}
				line(consumer, attribute, legacyDamage ? LegacyDamage.withWeaponDamage1_8_9(stack, modifier) : modifier, sharpness);
			});
		}
	}

	private static void line(final Consumer<Component> consumer, final Holder<Attribute> attribute,
			final AttributeModifier modifier, final int sharpness) {
		double amount = modifier.amount();
		if (attribute.value() == Attributes.ATTACK_DAMAGE.value() && modifier.is(Item.BASE_ATTACK_DAMAGE_ID)) {
			amount += sharpness * SHARPNESS_PER_LEVEL;
		}
		boolean multiplied = modifier.operation() != AttributeModifier.Operation.ADD_VALUE;
		double shown = multiplied ? amount * 100.0 : amount;
		Component name = Component.translatable(attribute.value().getDescriptionId());
		int operation = modifier.operation().id();
		if (amount > 0.0) {
			consumer.accept(Component.translatable("attribute.modifier.plus." + operation, MODIFIER_FORMAT.format(shown), name)
					.withStyle(ChatFormatting.BLUE));
		} else if (amount < 0.0) {
			consumer.accept(Component.translatable("attribute.modifier.take." + operation, MODIFIER_FORMAT.format(-shown), name)
					.withStyle(ChatFormatting.RED));
		}
	}
}
