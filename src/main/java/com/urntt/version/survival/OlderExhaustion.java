package com.urntt.version.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.player.Player;

/** {@link Features#EXHAUSTION}: how many times as much as now things cost in 1.8.9. */
public final class OlderExhaustion {
	/** A jump, and one while sprinting. */
	public static final float JUMP = 4.0F;
	public static final float SWIM = 1.5F;
	/** What a block of walking or sneaking cost, which is nothing now. */
	public static final float WALK = 0.01F;
	/** What someone suffers from inside, such as poison, costs nothing in either version. */
	public static final float DAMAGE = 3.0F;
	public static final float MINE = 5.0F;
	public static final float HUNGER = 5.0F;

	private OlderExhaustion() {
	}

	public static boolean isOlder(final Player player) {
		return VersionRules.is(Features.EXHAUSTION, GameVersion.V1_8_9, player);
	}

	/** What costs {@code player} the exhaustion {@code current} now, and {@code times} as much in 1.8.9. */
	public static float of(final Player player, final float current, final float times) {
		return isOlder(player) ? current * times : current;
	}
}
