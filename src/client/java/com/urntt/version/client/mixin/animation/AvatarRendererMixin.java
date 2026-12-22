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
 * in the inventory, stayed where it was. 1.7.10 did the same, but its model did not move down by 0.2 blocks (less the
 * players' scale of 0.9375) when it bent over, as {@code HumanoidModel.setupAnim} does since 1.8.
 */
@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
	/** The drop vanilla adds for a crouching player, in blocks at a scale of 1. */
	private static final double CROUCH_DROP = 2.0 / 16.0;
	/** How far the model of a crouching player moves down since 1.8, in blocks at a scale of 1. */
	private static final double MODEL_DROP = 3.2 / 16.0 * 0.9375;

	@ModifyReturnValue(method = "getRenderOffset(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)Lnet/minecraft/world/phys/Vec3;",
			at = @At("RETURN"))
	private Vec3 version$ownSneakOffset(final Vec3 offset, final AvatarRenderState state) {
		GameVersion version = VersionRules.client(Features.OWN_SNEAK_OFFSET);
		if (!state.isCrouching || version == GameVersion.CURRENT) {
			return offset;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		boolean own = player != null && state.id == player.getId();
		double raise = (own ? CROUCH_DROP : 0.0) + (version == GameVersion.V1_7_10 ? MODEL_DROP : 0.0);
		return offset.add(0.0, state.scale * raise, 0.0);
	}
}
