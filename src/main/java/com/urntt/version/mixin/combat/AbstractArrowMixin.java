package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#ARROW_WATER}: in water, 1.7.10's arrows kept 0.8 of their speed each tick ({@code ArrowEntity.tick});
 * since 1.8 it is 0.6. Tridents have a drag of their own. The client moves arrows too, with its side's version.
 *
 * <p>{@link Features#PUNCH_RESISTANCE}: vanilla weakens the push of Punch by the target's knockback resistance; 1.8.9 did
 * not ({@code ArrowEntity.tick}).
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	@Unique
	private static final float WATER_INERTIA_1_7_10 = 0.8F;

	@ModifyReturnValue(method = "getWaterInertia", at = @At("RETURN"))
	private float version$waterInertia(final float inertia) {
		return VersionRules.is(Features.ARROW_WATER, GameVersion.V1_7_10, (AbstractArrow) (Object) this)
				? WATER_INERTIA_1_7_10 : inertia;
	}

	/** What the resistance leaves of the push. */
	@ModifyExpressionValue(method = "doKnockback", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(DD)D"))
	private double version$ignoreResistance(final double remaining) {
		return VersionRules.is(Features.PUNCH_RESISTANCE, GameVersion.V1_8_9, (AbstractArrow) (Object) this) ? 1.0 : remaining;
	}
}
