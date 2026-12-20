package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#TARGET_MARGIN}: the client picks the entity the player targets among the boxes grown by each entity's
 * pick radius, which is 0 for nearly every entity. 1.8.9 grew every entity's box by 0.1 ({@code Entity.getTargetingMargin}),
 * except for item frames (0) and fireballs (1, as now). Only for the local player's pick. Vanilla servers accept the
 * hits, which they check against the real box with 3 blocks to spare.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
	@Unique
	private static final float TARGETING_MARGIN_1_8_9 = 0.1F;

	@WrapOperation(
			method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getPickRadius()F"))
	private static float version$targetingMargin(final Entity entity, final Operation<Float> original,
			@Local(argsOnly = true) final Entity except) {
		float radius = original.call(entity);
		if (radius == 0.0F && except instanceof LocalPlayer && !(entity instanceof ItemFrame)
				&& VersionRules.clientIs(Features.TARGET_MARGIN, GameVersion.V1_8_9)) {
			return TARGETING_MARGIN_1_8_9;
		}
		return radius;
	}
}
