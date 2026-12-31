package com.urntt.version.potion;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.server.ServerRules;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.Potions;

/** {@link Features#POTION_TIMES} and {@link Features#SPLASH_POTIONS}: how long potions last ({@code PotionHelper} in 1.8.9). */
public final class OlderPotions {
	/** What was left of the time when a potion was thrown, and what was added before it was rounded. */
	public static final float SPLASH_PART = 0.75F;
	private static final double SPLASH_ROUNDING = 0.5;

	private OlderPotions() {
	}

	/** Whether {@code feature} follows 1.8.9 in this game, for code that does not know the side it runs on. */
	public static boolean isOlder(final Feature feature) {
		// A client with a server in the same game is its host, so both follow the same version.
		return (ServerRules.current().isPresent() ? VersionRules.server(feature) : VersionRules.client(feature)) == GameVersion.V1_8_9;
	}

	/** The effects of {@code potion} in 1.8.9 where they lasted longer, or else {@code effects}. */
	public static List<MobEffectInstance> effects(final Potion potion, final List<MobEffectInstance> effects) {
		return Longer.EFFECTS.stream().filter(longer -> longer.potion() == potion).findFirst().map(Longer::effects).orElse(effects);
	}

	/** How many ticks of {@code duration} were left in 1.8.9 when the potion was thrown. */
	public static int splashTime(final int duration) {
		return (int) Math.round(duration * (double) SPLASH_PART + SPLASH_ROUNDING);
	}

	private record Longer(Potion potion, List<MobEffectInstance> effects) {
		private static final int EXTENDED = 2400;
		private static final int STRONG_POISON = 450;
		/** Made when the first potion is asked for, by when all are registered. */
		private static final List<Longer> EFFECTS = List.of(
				new Longer(Potions.LONG_POISON.value(), List.of(new MobEffectInstance(MobEffects.POISON, EXTENDED))),
				new Longer(Potions.LONG_REGENERATION.value(), List.of(new MobEffectInstance(MobEffects.REGENERATION, EXTENDED))),
				new Longer(Potions.STRONG_POISON.value(), List.of(new MobEffectInstance(MobEffects.POISON, STRONG_POISON, 1))));
	}
}
