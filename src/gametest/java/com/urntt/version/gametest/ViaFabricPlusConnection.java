package com.urntt.version.gametest;

import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.List;
import java.util.Optional;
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

	/** What the mod takes a server of {@code target} for, and which of {@code features} it leaves to ViaFabricPlus there. */
	record Treatment(String target, Optional<GameVersion> legacyVersion, List<String> emulated) {
	}

	/** How the mod treats servers of 1.7.2, 1.7.10, 1.8.x, and 1.9, without connecting to one. */
	static List<Treatment> treatments(final List<Feature> features) {
		ProtocolVersion before = ViaFabricPlus.api().targetVersion();
		try {
			return List.of(ProtocolVersion.v1_7_2, ProtocolVersion.v1_7_6, ProtocolVersion.v1_8, ProtocolVersion.v1_9).stream()
					.map(target -> treatment(target, features)).toList();
		} finally {
			ViaFabricPlus.api().setTargetVersion(before);
		}
	}

	private static Treatment treatment(final ProtocolVersion target, final List<Feature> features) {
		ViaFabricPlus.api().setTargetVersion(target);
		return new Treatment(target.getName(), ViaFabricPlusBridge.TARGET.legacyVersion(),
				features.stream().filter(ViaFabricPlusBridge.TARGET::emulates).map(Feature::id).toList());
	}
}
