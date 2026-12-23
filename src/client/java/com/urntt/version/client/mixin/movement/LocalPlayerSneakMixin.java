package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.client.movement.SneakSlowdown;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SNEAK_SLOWDOWN}: vanilla slows the input of a crouching or crawling player, and {@code aiStep} decides
 * whether the player crouches before it reads the keys, so by the sneak key of the tick before, and never while flying.
 * 1.8.9 went by the key of the same tick; see {@link SneakSlowdown}.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSneakMixin {
	@ModifyReturnValue(method = "isMovingSlowly", at = @At("RETURN"))
	private boolean version$slowedByKey(final boolean slow) {
		return VersionRules.clientIs(Features.SNEAK_SLOWDOWN, GameVersion.V1_8_9)
				? SneakSlowdown.byKey((LocalPlayer) (Object) this, slow) : slow;
	}
}
