package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#POSES}: 1.8.9 had no swimming and no crawling. Vanilla starts swimming when a sprinting player is
 * under water ({@code Entity.updateSwimming}), which also gives the {@code SWIMMING} pose (0.6 x 0.6) and the swimming
 * movement that follows the look direction, and it lets a player squeezed into a gap lower than a crouching player
 * crawl, in the same pose ({@code Player.updatePlayerPose}). With 1.8.9 the player never swims, and the crawling
 * fallback keeps the standing pose. Both sides apply it, each with its own version, like the poses themselves; the
 * client only computes the local player's pose.
 */
@Mixin(Player.class)
public abstract class PlayerPoseMixin {
	@Inject(method = "updateSwimming", at = @At("HEAD"), cancellable = true)
	private void version$noSwimming(final CallbackInfo info) {
		Player player = (Player) (Object) this;
		if (VersionRules.is(Features.POSES, GameVersion.V1_8_9, player)) {
			player.setSwimming(false);
			info.cancel();
		}
	}

	@ModifyArg(method = "updatePlayerPose",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setPose(Lnet/minecraft/world/entity/Pose;)V"))
	private Pose version$noCrawling(final Pose pose) {
		if (pose == Pose.SWIMMING && VersionRules.is(Features.POSES, GameVersion.V1_8_9, (Player) (Object) this)) {
			return Pose.STANDING;
		}
		return pose;
	}
}
