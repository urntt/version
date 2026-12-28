package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.network.protocol.BundlePacket;
import net.minecraft.network.protocol.Packet;

/** Records what the server sends the client, in order. */
public final class PacketRecorder {
	private static final List<Packet<?>> RECEIVED = new CopyOnWriteArrayList<>();

	private PacketRecorder() {
	}

	/** Called by the test-only mixin on a network thread, for each packet the client receives. */
	public static void record(final Packet<?> packet) {
		if (packet instanceof BundlePacket<?> bundle) {
			bundle.subPackets().forEach(PacketRecorder::record);
		} else {
			RECEIVED.add(packet);
		}
	}

	static void clear() {
		RECEIVED.clear();
	}

	static List<Packet<?>> received() {
		return List.copyOf(RECEIVED);
	}
}
