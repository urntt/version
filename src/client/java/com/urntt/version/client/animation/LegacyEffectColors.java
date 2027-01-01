package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Util;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * {@link Features#POTION_COLORS}: the colors that effects had until 1.19.3, and how 1.8.9 mixed them ({@code StatusEffect},
 * {@code StatusEffectStrings.getColor}). {@link Features#EFFECT_PARTICLES}: one mix for all particles around someone
 * ({@code LivingEntity.tickStatusEffects}).
 */
public final class LegacyEffectColors {
	/** The others have stayed the same. */
	private static final Map<Holder<MobEffect>, Integer> OLDER = Map.ofEntries(
			Map.entry(MobEffects.SPEED, 0x7CAFC6), Map.entry(MobEffects.SLOWNESS, 0x5A6C81), Map.entry(MobEffects.STRENGTH, 0x932423),
			Map.entry(MobEffects.INSTANT_DAMAGE, 0x430A09), Map.entry(MobEffects.JUMP_BOOST, 0x22FF4C),
			Map.entry(MobEffects.RESISTANCE, 0x99453A), Map.entry(MobEffects.FIRE_RESISTANCE, 0xE49A3A),
			Map.entry(MobEffects.WATER_BREATHING, 0x2E5299), Map.entry(MobEffects.INVISIBILITY, 0x7F8392),
			Map.entry(MobEffects.NIGHT_VISION, 0x1F1FA1), Map.entry(MobEffects.POISON, 0x4E9331), Map.entry(MobEffects.WITHER, 0x352A27));
	private static final int RGB = 0xFFFFFF;
	private static final int OPAQUE = 255;
	private static final int AMBIENT_ALPHA = 38;

	/** The older color by the newer one, of the effects and the potions in the registries. */
	private static Map<Integer, Integer> olderByNewer = Map.of();

	private LegacyEffectColors() {
	}

	/** The color of a potion with {@code contents}, or {@code none} if it has no effects that show. */
	public static int ofPotion(final PotionContents contents, final int none) {
		if (contents.customColor().isPresent() || !isOlder()) {
			return contents.getColorOr(none);
		}
		return mix(contents.getAllEffects()).orElse(none);
	}

	/** The color to draw instead of {@code color}, which the server has mixed. Mixes that are not recognized stay. */
	public static int shown(final int color) {
		if (!isOlder()) {
			return color;
		}
		if (olderByNewer.isEmpty()) {
			Map<Integer, Integer> colors = new HashMap<>();
			BuiltInRegistries.POTION.forEach(potion -> PotionContents.getColorOptional(potion.getEffects())
					.ifPresent(newer -> colors.put(newer & RGB, mix(potion.getEffects()).getAsInt())));
			OLDER.forEach((effect, older) -> colors.put(effect.value().getColor() & RGB, older));
			olderByNewer = Map.copyOf(colors);
		}
		Integer older = olderByNewer.get(color & RGB);
		return older == null ? color : color & ~RGB | older & RGB;
	}

	/** The same for the color in {@code particle}, if it has one. */
	public static ParticleOptions shown(final ParticleOptions particle) {
		return isColored(particle) ? withColor(shown(colorOf(particle))) : particle;
	}

	/**
	 * The next particle around {@code entity}, whose effects have {@code particles}.
	 *
	 * <p>Clients know the levels of their own player's effects only. Those of others count once.
	 */
	public static ParticleOptions choose(final LivingEntity entity, final List<ParticleOptions> particles, final RandomSource random) {
		List<ParticleOptions> colored = particles.stream().filter(LegacyEffectColors::isColored).toList();
		if (!VersionRules.clientIs(Features.EFFECT_PARTICLES, GameVersion.V1_8_9) || colored.isEmpty()) {
			return shown(Util.getRandom(particles, random));
		}
		OptionalInt own = entity == Minecraft.getInstance().player ? mix(entity.getActiveEffects()) : OptionalInt.empty();
		int color = own.orElseGet(() -> average(colored.stream().map(particle -> new Part(shown(colorOf(particle)), 1))).getAsInt());
		return withColor(ARGB.color(ARGB.alpha(colorOf(colored.getFirst())) < OPAQUE ? AMBIENT_ALPHA : OPAQUE, color));
	}

	private static boolean isOlder() {
		return VersionRules.clientIs(Features.POTION_COLORS, GameVersion.V1_8_9);
	}

	private static boolean isColored(final ParticleOptions particle) {
		return particle instanceof ColorParticleOption color && color.getType() == ParticleTypes.ENTITY_EFFECT;
	}

	private static int colorOf(final ParticleOptions particle) {
		ColorParticleOption color = (ColorParticleOption) particle;
		return ARGB.colorFromFloat(color.getAlpha(), color.getRed(), color.getGreen(), color.getBlue());
	}

	private static ParticleOptions withColor(final int color) {
		return ColorParticleOption.create(ParticleTypes.ENTITY_EFFECT, color);
	}

	/** Mixes the colors of {@code effects} that the player has chosen. */
	private static OptionalInt mix(final Iterable<MobEffectInstance> effects) {
		Stream.Builder<Part> parts = Stream.builder();
		for (MobEffectInstance effect : effects) {
			if (effect.isVisible()) {
				int newer = effect.getEffect().value().getColor();
				parts.add(new Part(isOlder() ? OLDER.getOrDefault(effect.getEffect(), newer) : newer, effect.getAmplifier() + 1));
			}
		}
		return average(parts.build());
	}

	/** Averages like 1.8.9, which added fractions of 255 once per level. */
	private static OptionalInt average(final Stream<Part> parts) {
		float[] sums = new float[4];
		parts.forEach(part -> {
			for (int i = 0; i < part.weight; i++) {
				sums[0] += ARGB.red(part.color) / 255.0F;
				sums[1] += ARGB.green(part.color) / 255.0F;
				sums[2] += ARGB.blue(part.color) / 255.0F;
				sums[3]++;
			}
		});
		return sums[3] == 0.0F ? OptionalInt.empty() : OptionalInt.of(ARGB.color((int) (sums[0] / sums[3] * 255.0F),
				(int) (sums[1] / sums[3] * 255.0F), (int) (sums[2] / sums[3] * 255.0F)));
	}

	private record Part(int color, int weight) {
	}
}
