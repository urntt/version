package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#POSITION_PACKETS}: vanilla sends the player's position once it moved more than 0.0002 blocks since
 * the last one sent, or after 20 ticks. 1.8.9 waited for 0.03 blocks ({@code ClientPlayerEntity.sendMovementPackets}).
 * The squared threshold in {@code sendPosition} becomes 1.8.9's; the 20-tick reminder stays.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
	/** 1.8.9's threshold, 0.03 blocks, squared. */
	private static final double POSITION_THRESHOLD_SQUARED_1_8_9 = 9.0E-4;

	@ModifyExpressionValue(method = "sendPosition",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;square(D)D"))
	private double version$positionThreshold(final double threshold) {
		return VersionRules.clientIs(Features.POSITION_PACKETS, GameVersion.V1_8_9) ? POSITION_THRESHOLD_SQUARED_1_8_9 : threshold;
	}
}
