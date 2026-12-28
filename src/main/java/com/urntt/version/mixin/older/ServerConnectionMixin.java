package com.urntt.version.mixin.older;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.older.JoiningConnection;
import com.urntt.version.older.OlderClient;
import com.urntt.version.older.OlderConnection;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Tells clients of older releases with the mod's edition for them what ViaVersion cannot ({@link OlderClient}), next to
 * the packet that it belongs to. For all other players, sending stays as it is.
 */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class ServerConnectionMixin implements OlderConnection {
	@Unique
	private volatile @Nullable OlderClient version$olderClient;

	@Override
	public @Nullable OlderClient version$olderClient() {
		return this.version$olderClient;
	}

	@Override
	public void version$setOlderClient(final OlderClient client) {
		this.version$olderClient = client;
	}

	@WrapMethod(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V")
	private void version$tellMore(final Packet<?> packet, final @Nullable ChannelFutureListener listener, final Operation<Void> original) {
		OlderClient client = this.version$olderClient;
		if (client == null || !client.isInTurn()) {
			original.call(packet, listener);
			return;
		}
		Packet<?> translated = client.translate(packet);
		if (translated != null) {
			original.call(translated, listener);
			client.onSent(translated);
		}
	}

	/** See {@link JoiningConnectionMixin}, which cannot do this because the method belongs to this class. */
	@WrapMethod(method = "handlePong")
	private void version$keepEarlyAnswer(final ServerboundPongPacket answer, final Operation<Void> original) {
		if (!(this instanceof JoiningConnection joining && joining.version$keep(answer))) {
			original.call(answer);
		}
	}
}
