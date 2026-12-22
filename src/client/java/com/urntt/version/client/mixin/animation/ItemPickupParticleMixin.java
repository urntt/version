package com.urntt.version.client.mixin.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#PICKUP_ANIM}: where an item flies when it is picked up. In 1.8.9 ({@code ItemPickupParticle}) that was
 * half a block above the feet. In 1.7.10 it was half a block below the entity's position, which was at the feet too,
 * except for the player themselves, whose position was at the height of the eyes.
 */
@Mixin(ItemPickupParticle.class)
public abstract class ItemPickupParticleMixin {
	/** How far above the feet 1.7.10's own player was, whether sneaking or not. */
	@Unique
	private static final double OWN_HEIGHT_1_7_10 = 1.62;
	@Unique
	private static final double OFFSET = 0.5;

	@Shadow
	@Final
	private Entity target;
	@Shadow
	protected double targetY;

	@Inject(method = "updatePosition", at = @At("TAIL"))
	private void version$legacyHeight(final CallbackInfo info) {
		switch (VersionRules.client(Features.PICKUP_ANIM)) {
			case V1_7_10 -> this.targetY = this.target.getY() + (this.target instanceof LocalPlayer ? OWN_HEIGHT_1_7_10 : 0.0) - OFFSET;
			case V1_8_9 -> this.targetY = this.target.getY() + OFFSET;
			default -> {
			}
		}
	}
}
