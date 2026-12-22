package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#MINING_FATIGUE}, for players on both sides: the client breaks blocks with this speed, and the server
 * checks how far a block was broken with it. Vanilla multiplies the speed by 0.3 to the power of Mining Fatigue's level
 * ({@code Player.getDestroySpeed}). 1.8.9 took 0.3, 0.09, 0.0027, and 0.00081 for the levels I, II, III, and IV and up
 * ({@code PlayerEntity.method_7351}), so from level III on it was ten times as slow. 1.7.10 took away 0.2 for each level
 * ({@code PlayerEntity.getMiningSpeed}), down to nothing from level V on.
 */
@Mixin(Player.class)
public abstract class PlayerMiningMixin {
	/** 1.8.9's factors for Mining Fatigue I, II, III, and IV and above. */
	private static final double[] FATIGUE_1_8_9 = {0.3, 0.09, 0.0027, 8.1E-4};
	private static final float FATIGUE_PER_LEVEL_1_7_10 = 0.2F;

	@WrapOperation(method = "getDestroySpeed", at = @At(value = "INVOKE", target = "Ljava/lang/Math;pow(DD)D"))
	private double version$legacyFatigue(final double base, final double exponent, final Operation<Double> original) {
		return switch (VersionRules.version(Features.MINING_FATIGUE, (Player) (Object) this)) {
			case V1_7_10 -> Math.max(1.0F - (float) exponent * FATIGUE_PER_LEVEL_1_7_10, 0.0F);
			case V1_8_9 -> {
				int amplifier = (int) exponent - 1;
				yield (float) FATIGUE_1_8_9[Math.min(Math.max(amplifier, 0), FATIGUE_1_8_9.length - 1)];
			}
			case CURRENT -> original.call(base, exponent);
		};
	}
}
