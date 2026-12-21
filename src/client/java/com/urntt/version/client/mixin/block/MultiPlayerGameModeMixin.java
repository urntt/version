package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#CLICK_PRECISION}: when the player uses an item on a block, vanilla sends the clicked point inside the
 * block as floats ({@code BlockHitResult.STREAM_CODEC}). 1.8.9 sent each coordinate as a byte of sixteenths, cut off
 * towards zero ({@code PlayerInteractBlockC2SPacket}), so the server decided, for example, which half a slab goes to
 * from the point rounded down to a sixteenth. Only the packet changes: the client's own prediction keeps the exact
 * point, as 1.8.9's did.
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
	/** 1.8.9's unit for the clicked point: a sixteenth of a block, sent in one unsigned byte. */
	private static final float STEPS = 16.0F;

	@WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startPrediction(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/multiplayer/prediction/PredictiveAction;)V"))
	private void version$sixteenthsOfABlock(final MultiPlayerGameMode gameMode, final ClientLevel level,
			final PredictiveAction action, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.CLICK_PRECISION, GameVersion.V1_8_9)) {
			original.call(gameMode, level, action);
			return;
		}
		original.call(gameMode, level, (PredictiveAction) sequence -> {
			Packet<ServerGamePacketListener> packet = action.predict(sequence);
			return packet instanceof ServerboundUseItemOnPacket use
					? new ServerboundUseItemOnPacket(use.hand(), inSixteenths(use.hitResult()), use.sequence())
					: packet;
		});
	}

	/** The hit with its point inside the block as 1.8.9's packet carried it to the server. */
	private static BlockHitResult inSixteenths(final BlockHitResult hit) {
		BlockPos pos = hit.getBlockPos();
		Vec3 location = hit.getLocation();
		Vec3 sent = new Vec3(pos.getX() + sixteenths(location.x - pos.getX()), pos.getY() + sixteenths(location.y - pos.getY()),
				pos.getZ() + sixteenths(location.z - pos.getZ()));
		return new BlockHitResult(sent, hit.getDirection(), pos, hit.isInside(), hit.isWorldBorderHit());
	}

	/** One coordinate written as a byte, {@code (int) (f * 16)}, and read back as an unsigned byte divided by 16. */
	private static double sixteenths(final double offset) {
		return (((int) ((float) offset * STEPS)) & 0xFF) / STEPS;
	}
}
