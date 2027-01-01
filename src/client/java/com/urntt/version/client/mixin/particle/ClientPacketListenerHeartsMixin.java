package com.urntt.version.client.mixin.particle;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#DAMAGE_HEARTS}: 1.8.9 had no hearts that show the damage of a hit. The server sends them to everyone near. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerHeartsMixin {
	@Inject(method = "handleParticleEvent", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V"))
	private void version$leaveOutHearts(final ClientboundLevelParticlesPacket packet, final CallbackInfo info) {
		if (packet.particle().getType() == ParticleTypes.DAMAGE_INDICATOR && VersionRules.client(Features.DAMAGE_HEARTS) != GameVersion.CURRENT) {
			info.cancel();
		}
	}
}
