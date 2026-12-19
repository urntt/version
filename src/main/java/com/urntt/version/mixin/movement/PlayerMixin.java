package com.urntt.version.mixin.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.LegacyMovement;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#SNEAK_EDGE} on both sides: with 1.8.9's rule, a sneaking player on the ground backs off from edges as
 * {@link LegacyMovement#backOffFromEdge} describes, for the player's own movement and for the server's check of it.
 * Vanilla's rule applies otherwise, and to every other kind of movement.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
	@Inject(method = "maybeBackOffFromEdge", at = @At("HEAD"), cancellable = true)
	private void version$backOffFromEdge(final Vec3 delta, final MoverType moverType, final CallbackInfoReturnable<Vec3> cir) {
		Player self = (Player) (Object) this;
		if (!VersionRules.is(Features.SNEAK_EDGE, GameVersion.V1_8_9, self)) {
			return;
		}
		boolean ownMovement = moverType == MoverType.SELF || moverType == MoverType.PLAYER;
		cir.setReturnValue(ownMovement && self.onGround() && self.isShiftKeyDown()
				? LegacyMovement.backOffFromEdge(self, delta)
				: delta);
	}
}
