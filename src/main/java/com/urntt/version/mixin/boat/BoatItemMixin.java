package com.urntt.version.mixin.boat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.boat.LegacyBoat;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BOATS}: 1.8.9 ({@code BoatItem.use}) puts boats onto the middle of a block, in one of four directions. */
@Mixin(BoatItem.class)
public abstract class BoatItemMixin {
	@WrapOperation(method = "getBoat", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;setInitialPos(DDD)V"))
	private void version$center(final AbstractBoat boat, final double x, final double y, final double z, final Operation<Void> original,
			@Local(argsOnly = true) final Level level, @Local(argsOnly = true) final HitResult hit) {
		if (hit instanceof BlockHitResult block && LegacyBoat.isOlder(level)) {
			BlockPos below = block.getBlockPos();
			if (level.getBlockState(below).is(Blocks.SNOW)) {
				below = below.below();
			}
			Vec3 top = Vec3.atBottomCenterOf(below.above());
			original.call(boat, top.x, top.y, top.z);
		} else {
			original.call(boat, x, y, z);
		}
	}

	@WrapOperation(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;setYRot(F)V"))
	private void version$turn(final AbstractBoat boat, final float yaw, final Operation<Void> original) {
		original.call(boat, LegacyBoat.isOlder(boat.level()) ? Mth.floor(yaw * 4.0F / 360.0F + 0.5) * 90.0F : yaw);
	}

	@WrapOperation(method = "use", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/Level;noCollision(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Z"))
	private boolean version$squeeze(final Level level, final Entity boat, final AABB box, final Operation<Boolean> original) {
		return original.call(level, boat, LegacyBoat.isOlder(level) ? box.deflate(0.1) : box);
	}
}
