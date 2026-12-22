package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.MovementPacket;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#ENTITY_PRECISION}: what the server tells the players about where an entity is, as 1.8.9's
 * {@code EntityTrackerEntry} did. Positions are rounded down to a 32nd of a block, and small changes of the position, the
 * rotation, or the speed are not sent until they add up. As now, everything is sent again from time to time.
 */
@Mixin(ServerEntity.class)
public abstract class ServerEntityPrecisionMixin {
	/** The steps per block that a position was sent in. */
	@Unique
	private static final double STEPS_PER_BLOCK = 32.0;
	/** How far an entity had to move along one axis to be sent: 4 of those steps. */
	@Unique
	private static final double SMALLEST_MOVE = 4.0 / STEPS_PER_BLOCK;
	/** How far an entity had to turn to be sent, in 256ths of a full turn, which rotations are still sent in. */
	@Unique
	private static final int SMALLEST_TURN = 4;
	@Unique
	private static final int FULL_TURN = 256;
	/** The square of how much an entity's speed had to change to be sent. */
	@Unique
	private static final double SMALLEST_SPEED_CHANGE_SQUARED = 0.02 * 0.02;

	@Shadow
	@Final
	private Entity entity;

	@Unique
	private boolean version$legacy() {
		return VersionRules.is(Features.ENTITY_PRECISION, GameVersion.V1_8_9, this.entity);
	}

	/** The position a new entity starts from, and the one that is compared with the last one sent. */
	@ModifyExpressionValue(method = {"<init>", "sendChanges"},
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;trackingPosition()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 version$roundedPosition(final Vec3 position) {
		return this.version$legacy()
				? new Vec3(version$rounded(position.x), version$rounded(position.y), version$rounded(position.z)) : position;
	}

	@Unique
	private static double version$rounded(final double coordinate) {
		return Math.floor(coordinate * STEPS_PER_BLOCK) / STEPS_PER_BLOCK;
	}

	@ModifyExpressionValue(method = "sendChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/network/protocol/game/VecDeltaCodec;delta(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 version$largeEnoughMove(final Vec3 delta) {
		boolean small = Math.abs(delta.x) < SMALLEST_MOVE && Math.abs(delta.y) < SMALLEST_MOVE && Math.abs(delta.z) < SMALLEST_MOVE;
		return small && this.version$legacy() ? Vec3.ZERO : delta;
	}

	/** The body's yaw and pitch and the head's yaw, each compared with the last one sent. */
	@ModifyExpressionValue(method = "sendChanges", at = @At(value = "INVOKE", target = "Ljava/lang/Math;abs(I)I"))
	private int version$largeEnoughTurn(final int turn) {
		return Math.min(turn, FULL_TURN - turn) < SMALLEST_TURN && this.version$legacy() ? 0 : turn;
	}

	/** An entity that stopped is still always sent, because the current code asks for that itself. */
	@WrapOperation(method = "sendChanges", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private double version$largeEnoughSpeedChange(final Vec3 speed, final Vec3 lastSent, final Operation<Double> original) {
		double change = original.call(speed, lastSent);
		boolean small = change <= SMALLEST_SPEED_CHANGE_SQUARED && speed.lengthSqr() > 0.0;
		return small && this.version$legacy() ? 0.0 : change;
	}

	/** Packets with a full position carry exact rotations now; they were as coarse as in every other packet. */
	@ModifyReturnValue(method = "createMovePacket", at = @At("RETURN"))
	private @Nullable MovementPacket<ClientGamePacketListener> version$coarseRotation(
			final @Nullable MovementPacket<ClientGamePacketListener> packet) {
		if (packet instanceof ClientboundEntityPositionSyncPacket sync && this.version$legacy()) {
			return new ClientboundEntityPositionSyncPacket(sync.id(), sync.position(), version$coarse(sync.yRot()),
					version$coarse(sync.xRot()), version$coarse(sync.yHeadRot()), sync.onGround());
		}
		return packet;
	}

	@Unique
	private static float version$coarse(final float degrees) {
		return Mth.unpackDegrees(Mth.packDegrees(degrees));
	}
}
