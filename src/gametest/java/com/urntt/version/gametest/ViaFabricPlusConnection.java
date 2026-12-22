package com.urntt.version.gametest;

import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/**
 * Connects to old servers through ViaFabricPlus for the client game tests. It references ViaFabricPlus classes, so use
 * it only while ViaFabricPlus is installed, and on the client thread.
 */
final class ViaFabricPlusConnection {
	private ViaFabricPlusConnection() {
	}

	/** Connects to a 1.8.x server, as from the server list with the server's version set to 1.8.x there. */
	static void connect(final Minecraft client, final String address) {
		ServerData server = new ServerData("1.8.9", address, ServerData.Type.OTHER);
		ViaFabricPlus.api().protocolTranslation().setServerVersion(server, ProtocolVersion.v1_8);
		ConnectScreen.startConnecting(client.gui.screen(), client, ServerAddress.parseString(address), server, false, null);
	}
}
