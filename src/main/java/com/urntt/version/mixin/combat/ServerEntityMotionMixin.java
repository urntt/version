package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.combat.LegacyMotion;
import com.urntt.version.feature.Features;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Sends a player the speed that {@link LegacyMotion} chose for a hit with 1.7.10's {@link Features#KNOCKBACK}. */
@Mixin(ServerEntity.class)
public abstract class ServerEntityMotionMixin {
	@WrapOperation(method = "sendChanges", at = @At(value = "NEW",
			target = "(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/network/protocol/game/ClientboundSetEntityMotionPacket;"))
	private ClientboundSetEntityMotionPacket version$speedAtHit(final Entity entity,
			final Operation<ClientboundSetEntityMotionPacket> original) {
		if (entity instanceof LegacyMotion.Holder holder) {
			Vec3 speed = holder.version$speedToSend();
			holder.version$setSpeedToSend(null);
			if (speed != null) {
				return new ClientboundSetEntityMotionPacket(entity.getId(), speed);
			}
		}
		return original.call(entity);
	}
}
