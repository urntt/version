package com.urntt.version.mixin.boat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.boat.LegacyBoat;
import com.urntt.version.boat.LegacyBoatAccess;
import com.urntt.version.feature.Features;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BOATS}: the server learns here how far a client has rowed. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class RowedBoatMixin {
	@WrapOperation(method = "handleMoveVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;"
			+ "updateFallDistanceAndCheckFallDamageForClientControlledEntity(Lnet/minecraft/world/phys/Vec3;Z)V"))
	private void version$watch(final Entity vehicle, final Vec3 step, final boolean onGround, final Operation<Void> original) {
		if (vehicle instanceof LegacyBoatAccess boat && vehicle.level() instanceof ServerLevel level && LegacyBoat.isOlder(level)) {
			boat.version$legacyBoat().follow(level, step);
		}
		original.call(vehicle, step, onGround);
	}
}
