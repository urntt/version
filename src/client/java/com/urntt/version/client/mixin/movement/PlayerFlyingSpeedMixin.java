package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#FLY_SPRINT}: 1.7.10 flew at the same speed while sprinting; since 1.8 at twice the speed. */
@Mixin(Player.class)
public abstract class PlayerFlyingSpeedMixin {
	/** The first check is the one for flying; the second is for moving through the air without flying. */
	@ModifyExpressionValue(method = "getFlyingSpeed",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;isSprinting()Z", ordinal = 0))
	private boolean version$sprintingSpeedsUpFlying(final boolean sprinting) {
		return sprinting && !((Object) this instanceof LocalPlayer
				&& VersionRules.clientIs(Features.FLY_SPRINT, GameVersion.V1_7_10));
	}
}
