package com.urntt.version.client.sound;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * The sounds Minecraft 1.8.9 did not have, which its features silence. See {@code docs/behavior.md}.
 *
 * <p>1.8.9's {@code PlayerEntity.attack} played no sound of its own, and putting on armor played none; both came in 1.9.
 */
public final class LegacySounds {
	/** The attack sounds: strong, weak, sweeping, critical, knockback, and no damage. */
	private static final Set<Identifier> ATTACK = Stream.of(SoundEvents.PLAYER_ATTACK_STRONG,
			SoundEvents.PLAYER_ATTACK_WEAK, SoundEvents.PLAYER_ATTACK_SWEEP, SoundEvents.PLAYER_ATTACK_CRIT,
			SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundEvents.PLAYER_ATTACK_NODAMAGE).map(SoundEvent::location)
			.collect(Collectors.toUnmodifiableSet());
	/**
	 * The sounds of putting on what players wear: each armor material, elytra, and the generic one of heads and
	 * pumpkins. The armor of wolves and nautiluses, which 1.8.9 did not have either, is not part of the feature.
	 */
	private static final Set<Identifier> ARMOR = Stream.of(SoundEvents.ARMOR_EQUIP_LEATHER,
			SoundEvents.ARMOR_EQUIP_CHAIN, SoundEvents.ARMOR_EQUIP_IRON, SoundEvents.ARMOR_EQUIP_GOLD,
			SoundEvents.ARMOR_EQUIP_DIAMOND, SoundEvents.ARMOR_EQUIP_NETHERITE, SoundEvents.ARMOR_EQUIP_COPPER,
			SoundEvents.ARMOR_EQUIP_TURTLE, SoundEvents.ARMOR_EQUIP_ELYTRA, SoundEvents.ARMOR_EQUIP_GENERIC)
			.map(Holder::value).map(SoundEvent::location).collect(Collectors.toUnmodifiableSet());

	private LegacySounds() {
	}

	/** Whether the sound with {@code id} is silenced by the features the client follows now. */
	public static boolean silenced(final Identifier id) {
		if (ATTACK.contains(id)) {
			return VersionRules.clientIs(Features.ATTACK_SOUNDS, GameVersion.V1_8_9);
		}
		if (ARMOR.contains(id)) {
			return VersionRules.clientIs(Features.ARMOR_SOUNDS, GameVersion.V1_8_9);
		}
		return false;
	}
}
