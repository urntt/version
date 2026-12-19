package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.camera.LegacyLook;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#TARGET_LAG}: the client picks the block and the entity the player targets
 * ({@code LocalPlayer.raycastHitResult}) along the camera's direction, which follows the mouse on every frame. 1.8.9
 * picked along {@link LegacyLook}, whose yaw only follows the mouse once per tick, so a click right after a turn still
 * aimed where the player looked at the last tick. This mixin changes the direction for the entity; {@link EntityPickMixin}
 * changes it for the block. Only for the local player.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerPickMixin {
	@WrapOperation(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 version$entityPickDirection(final Entity cameraEntity, final float partialTicks,
			final Operation<Vec3> original) {
		if (cameraEntity instanceof LocalPlayer player && VersionRules.clientIs(Features.TARGET_LAG, GameVersion.V1_8_9)) {
			return LegacyLook.viewVector(player, partialTicks);
		}
		return original.call(cameraEntity, partialTicks);
	}
}
