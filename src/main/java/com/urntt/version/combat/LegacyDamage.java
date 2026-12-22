package com.urntt.version.combat;

import java.util.Map;
import java.util.OptionalDouble;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import org.jspecify.annotations.Nullable;

/** 1.8.9's damage numbers, for the damage features' mixins. */
public final class LegacyDamage {
	/**
	 * The attack damage a weapon added in 1.8.9, on top of the wielder's own: 4 for swords, 3 for axes, 2 for pickaxes and
	 * 1 for shovels ({@code SwordItem}, {@code AxeItem}, {@code PickaxeItem}, {@code ShovelItem}), plus the material's
	 * bonus of 0 for wood and gold, 1 for stone, 2 for iron and 3 for diamond ({@code Item.ToolMaterial}). Weapons that
	 * 1.8.9 did not have keep their current values.
	 */
	private static final Map<Item, Double> WEAPONS_1_8_9 = Map.ofEntries(
			Map.entry(Items.WOODEN_SWORD, 4.0), Map.entry(Items.STONE_SWORD, 5.0), Map.entry(Items.IRON_SWORD, 6.0),
			Map.entry(Items.GOLDEN_SWORD, 4.0), Map.entry(Items.DIAMOND_SWORD, 7.0),
			Map.entry(Items.WOODEN_AXE, 3.0), Map.entry(Items.STONE_AXE, 4.0), Map.entry(Items.IRON_AXE, 5.0),
			Map.entry(Items.GOLDEN_AXE, 3.0), Map.entry(Items.DIAMOND_AXE, 6.0),
			Map.entry(Items.WOODEN_PICKAXE, 2.0), Map.entry(Items.STONE_PICKAXE, 3.0), Map.entry(Items.IRON_PICKAXE, 4.0),
			Map.entry(Items.GOLDEN_PICKAXE, 2.0), Map.entry(Items.DIAMOND_PICKAXE, 5.0),
			Map.entry(Items.WOODEN_SHOVEL, 1.0), Map.entry(Items.STONE_SHOVEL, 2.0), Map.entry(Items.IRON_SHOVEL, 3.0),
			Map.entry(Items.GOLDEN_SHOVEL, 1.0), Map.entry(Items.DIAMOND_SHOVEL, 4.0));

	/** Sharpness's bonus per level in 1.8.9 ({@code DamageEnchantment.getAttackDamage}). */
	private static final float SHARPNESS_PER_LEVEL_1_8_9 = 1.25F;
	/** Vanilla's Sharpness: 1 at the first level and 0.5 for each one above it ({@code enchantment/sharpness.json}). */
	private static final float SHARPNESS_FIRST_LEVEL = 1.0F;
	private static final float SHARPNESS_PER_LEVEL_ABOVE_FIRST = 0.5F;

	/** Strength multiplied the attack damage by 1 + 1.3 per level, Weakness took 0.5 per level ({@code DamageModifierStatusEffect}). */
	private static final double STRENGTH_PER_LEVEL_1_8_9 = 1.3;
	private static final double WEAKNESS_PER_LEVEL_1_8_9 = -0.5;

	/** The armor that takes 1/25 of the damage per point in 1.8.9 ({@code LivingEntity.applyArmorToDamage}). */
	private static final float ARMOR_SCALE = 25.0F;

	/** The highest sum of the armor's protection in 1.8.9, before the random part ({@code EnchantmentHelper.getProtectionAmount}). */
	private static final int MAX_PROTECTION_1_8_9 = 25;

	private LegacyDamage() {
	}

	/** The attack damage {@code stack}'s own modifier adds in 1.8.9, if 1.8.9 had that weapon. */
	private static OptionalDouble weaponDamage(final ItemStack stack) {
		Double damage = WEAPONS_1_8_9.get(stack.getItem());
		return damage == null ? OptionalDouble.empty() : OptionalDouble.of(damage);
	}

	/**
	 * {@code modifier} of {@code stack}, or the one with 1.8.9's amount if it is the attack damage that a weapon 1.8.9 had
	 * comes with. A damage that a server or a command gave the stack stays as it is.
	 */
	public static AttributeModifier withWeaponDamage1_8_9(final ItemStack stack, final AttributeModifier modifier) {
		OptionalDouble damage = weaponDamage(stack);
		return damage.isPresent() && isWeaponDamage(modifier) && isOwnModifier(stack, modifier)
				? new AttributeModifier(modifier.id(), damage.getAsDouble(), modifier.operation()) : modifier;
	}

	/** Whether {@code modifier} is the attack damage a weapon itself adds. */
	private static boolean isWeaponDamage(final AttributeModifier modifier) {
		return modifier.id().equals(Item.BASE_ATTACK_DAMAGE_ID) && modifier.operation() == AttributeModifier.Operation.ADD_VALUE;
	}

	/** Whether every stack of {@code stack}'s item comes with {@code modifier}. */
	private static boolean isOwnModifier(final ItemStack stack, final AttributeModifier modifier) {
		return stack.getPrototype().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY).modifiers().stream()
				.anyMatch(entry -> entry.modifier().equals(modifier));
	}

	/** {@code damage}, which includes vanilla's Sharpness bonus of {@code weapon}, with 1.8.9's bonus instead. */
	public static float withSharpness1_8_9(final ServerLevel level, final ItemStack weapon, final float damage) {
		int sharpness = level(level, Enchantments.SHARPNESS, weapon);
		if (sharpness <= 0) {
			return damage;
		}
		float current = SHARPNESS_FIRST_LEVEL + SHARPNESS_PER_LEVEL_ABOVE_FIRST * (sharpness - 1);
		return damage - current + SHARPNESS_PER_LEVEL_1_8_9 * sharpness;
	}

	/**
	 * 1.8.9's attack damage modifier of {@code effect} at {@code amplifier}, with the id of vanilla's, or {@code null} if
	 * the effect's modifier did not change.
	 */
	public static @Nullable AttributeModifier effectDamage(final MobEffect effect, final AttributeModifier modifier, final int amplifier) {
		if (effect == MobEffects.STRENGTH.value()) {
			return new AttributeModifier(modifier.id(), STRENGTH_PER_LEVEL_1_8_9 * (amplifier + 1),
					AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
		}
		if (effect == MobEffects.WEAKNESS.value()) {
			return new AttributeModifier(modifier.id(), WEAKNESS_PER_LEVEL_1_8_9 * (amplifier + 1), AttributeModifier.Operation.ADD_VALUE);
		}
		return null;
	}

	/** {@code damage} after {@code armor} points the 1.8.9 way: without toughness, and the same share for any damage. */
	public static float afterArmor1_8_9(final float damage, final float armor) {
		return damage * Math.max(0.0F, ARMOR_SCALE - armor) / ARMOR_SCALE;
	}

	/**
	 * 1.8.9's protection of {@code victim}'s armor against {@code source} ({@code EnchantmentHelper.getProtectionAmount}):
	 * each protection enchantment that covers the damage gives (6 + level²) / 3 times its factor, rounded down; the sum,
	 * at most 25, then counts between half of it and all of it, at random. Vanilla caps the result at 20 when it applies
	 * it.
	 */
	public static float protection1_8_9(final ServerLevel level, final LivingEntity victim, final DamageSource source) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return 0.0F;
		}
		int sum = 0;
		for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
			ItemStack armor = victim.getItemBySlot(slot);
			sum += protection(level, Enchantments.PROTECTION, armor, 0.75F, true);
			sum += protection(level, Enchantments.FIRE_PROTECTION, armor, 1.25F, source.is(DamageTypeTags.IS_FIRE));
			sum += protection(level, Enchantments.FEATHER_FALLING, armor, 2.5F, source.is(DamageTypeTags.IS_FALL));
			sum += protection(level, Enchantments.BLAST_PROTECTION, armor, 1.5F, source.is(DamageTypeTags.IS_EXPLOSION));
			sum += protection(level, Enchantments.PROJECTILE_PROTECTION, armor, 1.5F, source.is(DamageTypeTags.IS_PROJECTILE));
		}
		int capped = Math.clamp(sum, 0, MAX_PROTECTION_1_8_9);
		return (capped + 1 >> 1) + victim.getRandom().nextInt((capped >> 1) + 1);
	}

	private static int protection(final ServerLevel level, final ResourceKey<Enchantment> key, final ItemStack armor,
			final float factor, final boolean covers) {
		int enchantment = covers ? level(level, key, armor) : 0;
		return enchantment > 0 ? (int) Math.floor((6 + enchantment * enchantment) / 3.0F * factor) : 0;
	}

	private static int level(final ServerLevel level, final ResourceKey<Enchantment> key, final ItemStack stack) {
		Holder<Enchantment> enchantment = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
		return EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack);
	}
}
