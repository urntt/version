package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.function.Predicate;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * How far the client picks entities.
 *
 * <p>{@link Features#CREATIVE_REACH}: in creative mode, the client picks entities up to its entity interaction range, 3
 * plus 2. 1.8.9 picked them up to 6 ({@code GameRenderer.updateTargetedEntity} with {@code hasExtendedReach}); blocks
 * were 5 in both. Vanilla servers accept the hits, which they check with 3 blocks to spare.
 *
 * <p>{@link Features#TARGET_BEHIND}: now an entity out of reach also hides a block behind it that is within reach.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerReachMixin {
	@Unique
	private static final double CREATIVE_ENTITY_REACH_1_8_9 = 6.0;

	@ModifyExpressionValue(method = "raycastHitResult",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;entityInteractionRange()D"))
	private double version$creativeReach(final double range) {
		if (((LocalPlayer) (Object) this).isCreative() && VersionRules.clientIs(Features.CREATIVE_REACH, GameVersion.V1_8_9)) {
			return CREATIVE_ENTITY_REACH_1_8_9;
		}
		return range;
	}

	/** 1.7.10 only looked for entities within the reach for entities, so a block behind a farther one stayed the target. */
	@WrapOperation(method = "pick(Lnet/minecraft/world/entity/Entity;DDF)Lnet/minecraft/world/phys/HitResult;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
	private static @Nullable EntityHitResult version$entitiesWithinReach(final Entity except, final Vec3 from, final Vec3 to,
			final AABB box, final Predicate<Entity> matching, final double maxDistanceSq,
			final Operation<EntityHitResult> original, @Local(argsOnly = true, ordinal = 1) final double entityReach) {
		double distance = to.distanceTo(from);
		if (distance <= entityReach || !VersionRules.clientIs(Features.TARGET_BEHIND, GameVersion.V1_7_10)) {
			return original.call(except, from, to, box, matching, maxDistanceSq);
		}
		return original.call(except, from, from.lerp(to, entityReach / distance), box, matching, entityReach * entityReach);
	}
}
