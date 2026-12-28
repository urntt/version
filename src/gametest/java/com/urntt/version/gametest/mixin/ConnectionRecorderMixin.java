package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.EarlyAnswers;
import com.urntt.version.gametest.PacketRecorder;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundPingPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records what the client receives, whatever it does with it, and answers pings in its place ({@link EarlyAnswers}). */
@Mixin(Connection.class)
public abstract class ConnectionRecorderMixin {
	@Shadow
	@Final
	private PacketFlow receiving;
	@Shadow
	private volatile @Nullable PacketListener packetListener;

	@Shadow
	protected abstract void channelRead0(ChannelHandlerContext context, Packet<?> packet);

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"), cancellable = true)
	private void versionTest$record(final ChannelHandlerContext context, final Packet<?> packet, final CallbackInfo info) {
		if (this.receiving == PacketFlow.CLIENTBOUND) {
			PacketRecorder.record(packet);
		} else if (packet instanceof ServerboundCustomPayloadPacket && this.packetListener instanceof ServerConfigurationPacketListenerImpl
				&& EarlyAnswers.isEnabled()) {
			info.cancel();
		}
	}

	@Inject(method = "doSendPacket", at = @At("HEAD"), cancellable = true)
	private void versionTest$answerEarly(final Packet<?> packet, final @Nullable ChannelFutureListener listener, final boolean flush,
			final CallbackInfo info) {
		if (this.receiving == PacketFlow.SERVERBOUND && packet instanceof ClientboundPingPacket ping && EarlyAnswers.answer()) {
			info.cancel();
			this.channelRead0(null, new ServerboundPongPacket(ping.getId()));
		}
	}
}
