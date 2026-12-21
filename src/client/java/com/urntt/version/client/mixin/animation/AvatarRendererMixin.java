package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#OWN_SNEAK_OFFSET}: vanilla draws every crouching player 2/16 of a block lower
 * ({@code AvatarRenderer.getRenderOffset}). 1.8.9 lowered sneaking players by 0.125 only when they were not the
 * client's own player ({@code PlayerEntityRenderer.render}), so the player's own sneaking body, in third person and
 * in the inventory, stayed where it was.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	/** The drop vanilla adds for a crouching player, in blocks at a scale of 1. */
	private static final double CROUCH_DROP = 2.0 / 16.0;

	@ModifyReturnValue(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;",
			at = @At("RETURN"))
	private Vec3 version$ownSneakOffset(final Vec3 offset, final AvatarRenderState state) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (state.isCrouching && player != null && state.id == player.getId()
				&& VersionRules.clientIs(Features.OWN_SNEAK_OFFSET, GameVersion.V1_8_9)) {
			return offset.add(0.0, state.scale * CROUCH_DROP, 0.0);
		}
		return offset;
	}
}
