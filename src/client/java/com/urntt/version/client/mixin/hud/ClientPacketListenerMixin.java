package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacyTabList;
import com.urntt.version.feature.Features;
import it.unimi.dsi.fastutil.objects.ReferenceLinkedOpenHashSet;
import java.util.Set;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#TAB_LIST}: keeps what 1.7.10's player list needs and the game forgets, how many players the server has
 * room for and the order in which the players came. The game itself sorts them, so for it nothing changes.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin implements LegacyTabList.MaxPlayers {
	@Shadow
	@Final
	@Mutable
	private Set<PlayerInfo> listedPlayers;

	@Unique
	private int version$maxPlayers;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$keepOrder(final CallbackInfo ci) {
		this.listedPlayers = new ReferenceLinkedOpenHashSet<>(this.listedPlayers);
	}

	@Inject(method = "handleLogin", at = @At("RETURN"))
	private void version$keepMaxPlayers(final ClientboundLoginPacket packet, final CallbackInfo ci) {
		this.version$maxPlayers = packet.maxPlayers();
	}

	@Override
	public int version$getMaxPlayers() {
		return this.version$maxPlayers;
	}
}
