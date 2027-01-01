package com.urntt.version;

import com.urntt.version.command.VersionCommandExtension;
import com.urntt.version.light.ServerRelighting;
import com.urntt.version.light.WaterLight;
import com.urntt.version.network.SuggestionsPayload;
import com.urntt.version.network.VersionNetworking;
import com.urntt.version.older.OlderClient;
import com.urntt.version.server.ChatLength;
import com.urntt.version.server.ServerRules;
import java.util.Collection;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * The part of the mod that both sides load: the server's rules, the payload that suggests them to clients, and the
 * {@code /version} subcommands.
 */
public final class VersionMod implements ModInitializer {
	public static final String MOD_ID = "version";

	@Override
	public void onInitialize() {
		VersionNetworking.register();
		WaterLight.register();
		ServerRelighting.register();
		ChatLength.register();
		CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> VersionCommandExtension.register(dispatcher));

		// The rules belong to the running server: a dedicated server reads them from its file when it starts, an
		// integrated server follows its host. They are dropped when the server stops.
		ServerLifecycleEvents.SERVER_STARTING.register(ServerRules::start);
		ServerLifecycleEvents.SERVER_STOPPED.register(ServerRules::stop);
		ServerPlayConnectionEvents.JOIN.register((listener, sender, server) -> onChannels(listener.player, ServerPlayNetworking.getSendable(listener.player)));
		// Clients of older releases, which join through ViaVersion, only say after that which payloads they take. For the
		// others, this is also called while their connection is still being made, when nothing can be sent. They join after that.
		ClientboundPlayChannelEvents.REGISTER.register((listener, sender, server, channels) -> {
			if (server.getPlayerList().getPlayer(listener.player.getUUID()) == listener.player) {
				onChannels(listener.player, channels);
			}
		});
	}

	private static void onChannels(final ServerPlayer player, final Collection<Identifier> channels) {
		if (channels.contains(SuggestionsPayload.TYPE.id())) {
			VersionNetworking.sendSuggestions(player);
		}
		OlderClient.onChannels(player, channels);
	}
}
