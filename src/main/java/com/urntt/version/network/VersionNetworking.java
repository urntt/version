package com.urntt.version.network;

import com.urntt.version.server.ServerRules;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * Sends the server's versions to clients that have the mod. Clients without it never receive anything.
 */
public final class VersionNetworking {
	private VersionNetworking() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(SuggestionsPayload.TYPE, SuggestionsPayload.CODEC);
	}

	/** Sends the running server's suggestions to {@code player}, if the player's client has the mod. */
	public static void sendSuggestions(final ServerPlayer player) {
		if (ServerPlayNetworking.canSend(player, SuggestionsPayload.TYPE)) {
			ServerRules.current().ifPresent(rules -> ServerPlayNetworking.send(player, new SuggestionsPayload(rules.suggestions())));
		}
	}

	/** Sends the running server's suggestions to every player whose client has the mod. */
	public static void broadcastSuggestions(final MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			sendSuggestions(player);
		}
	}
}
