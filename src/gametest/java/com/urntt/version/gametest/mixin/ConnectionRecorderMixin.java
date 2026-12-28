package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.PacketRecorder;
import io.netty.channel.ChannelHandlerContext;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records what the client receives, whatever it does with it. */
@Mixin(Connection.class)
public abstract class ConnectionRecorderMixin {
	@Shadow
	@Final
	private PacketFlow receiving;

	@Inject(method = "channelRead0(Lio/netty/channel/ChannelHandlerContext;Lnet/minecraft/network/protocol/Packet;)V", at = @At("HEAD"))
	private void versionTest$record(final ChannelHandlerContext context, final Packet<?> packet, final CallbackInfo info) {
		if (this.receiving == PacketFlow.CLIENTBOUND) {
			PacketRecorder.record(packet);
		}
	}
}
