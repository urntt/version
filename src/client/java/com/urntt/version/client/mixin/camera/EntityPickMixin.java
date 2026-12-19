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
 * {@link Features#TARGET_LAG} for the block the local player targets: see {@link LocalPlayerPickMixin}. Other entities
 * keep vanilla's direction.
 */
@Mixin(Entity.class)
public abstract class EntityPickMixin {
	@WrapOperation(method = "pick(DFZ)Lnet/minecraft/world/phys/HitResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewVector(F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 version$blockPickDirection(final Entity entity, final float partialTicks, final Operation<Vec3> original) {
		if (entity instanceof LocalPlayer player && VersionRules.clientIs(Features.TARGET_LAG, GameVersion.V1_8_9)) {
			return LegacyLook.viewVector(player, partialTicks);
		}
		return original.call(entity, partialTicks);
	}
}
