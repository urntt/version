package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.client.camera.LegacyEyeHeight;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * <ul>
 *   <li>{@link Features#SNEAK_CAMERA}: vanilla's camera moves halfway towards the entity's eye height each tick
 *       ({@code Camera.tick}) and interpolates between the last two steps. 1.8.9 placed the camera at the eye height
 *       itself ({@code GameRenderer.transformCamera} read {@code getStandingEyeHeight}), so starting or stopping to sneak
 *       moved it at once. For 1.7.10, see {@link LegacyEyeHeight}.</li>
 *   <li>{@link Features#HURT_TILT}: the camera's hurt tilt turns by the direction the hit came from, which the server
 *       sends for players. In 1.8.9 the client set that direction to 0 whenever an entity was hurt
 *       ({@code LivingEntity.handleStatus}) and never learned it, so the camera always tilted the same way. The value
 *       becomes 0 where the camera hands it to the renderer, which uses it for the world and for the hand.</li>
 * </ul>
 */
@Mixin(Camera.class)
public abstract class CameraMixin {
	@Shadow
	private Entity entity;

	@ModifyExpressionValue(method = "alignWithEntity",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;lerp(FFF)F"))
	private float version$eyeHeight(final float smoothed, @Local(argsOnly = true) final float partialTicks) {
		return switch (VersionRules.client(Features.SNEAK_CAMERA)) {
			case V1_7_10 -> LegacyEyeHeight.get(this.entity, partialTicks);
			case V1_8_9 -> this.entity.getEyeHeight();
			case CURRENT -> smoothed;
		};
	}

	@ModifyExpressionValue(method = "extractRenderState",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getHurtDir()F"))
	private float version$hurtDirection(final float direction) {
		return VersionRules.clientIs(Features.HURT_TILT, GameVersion.V1_8_9) ? 0.0F : direction;
	}
}
