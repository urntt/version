package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#CREATIVE_REACH}: in creative mode, the client picks entities up to its entity interaction range, 3
 * plus 2. 1.8.9 picked them up to 6 ({@code GameRenderer.updateTargetedEntity} with {@code hasExtendedReach}); blocks
 * were 5 in both. Vanilla servers accept the hits, which they check with 3 blocks to spare.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerReachMixin {
	@Unique
	private static final double CREATIVE_ENTITY_REACH_1_8_9 = 6.0;

	@ModifyExpressionValue(method = "raycastHitResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;entityInteractionRange()D"))
	private double version$creativeReach(final double range) {
		if (((LocalPlayer) (Object) this).isCreative() && VersionRules.clientIs(Features.CREATIVE_REACH, GameVersion.V1_8_9)) {
			return CREATIVE_ENTITY_REACH_1_8_9;
		}
		return range;
	}
}
