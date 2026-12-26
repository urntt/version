package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.block.SolidClipContext;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#BUCKET_AIM}: a bucket looks for its block itself, on both sides. 1.8.9's full buckets looked past
 * blocks without a collision box ({@code BucketItem.use}), so they poured behind grass; empty ones did not.
 */
@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
	@Shadow
	@Final
	private Fluid content;

	@WrapOperation(method = "use", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/BucketItem;getPlayerPOVHitResult(Lnet/minecraft/world/level/Level;"
					+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/ClipContext$Fluid;)"
					+ "Lnet/minecraft/world/phys/BlockHitResult;"))
	private BlockHitResult version$lookPastGrass(final Level level, final Player player, final ClipContext.Fluid fluid,
			final Operation<BlockHitResult> original) {
		if (this.content == Fluids.EMPTY || !VersionRules.is(Features.BUCKET_AIM, GameVersion.V1_8_9, player)) {
			return original.call(level, player, fluid);
		}
		Vec3 from = player.getEyePosition();
		Vec3 to = from.add(Vec3.directionFromRotation(player.getXRot(), player.getYRot()).scale(player.blockInteractionRange()));
		return level.clip(new SolidClipContext(from, to, fluid, player));
	}
}
