package com.urntt.version.network;

import com.urntt.version.VersionMod;
import io.netty.buffer.ByteBuf;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Clientbound: the versions a server with the mod applies, by feature id, which it suggests to the player. Sent when
 * the player joins, or once their client takes it if that is later, and whenever the server's versions change. A client
 * treats a server as one with the mod once it receives this payload.
 *
 * @param versions the version id of every suggested feature, by feature id
 */
public record SuggestionsPayload(Map<String, String> versions) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<SuggestionsPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "suggestions"));
	public static final StreamCodec<ByteBuf, SuggestionsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.<ByteBuf, String, String, Map<String, String>>map(LinkedHashMap::new, ByteBufCodecs.STRING_UTF8,
					ByteBufCodecs.STRING_UTF8),
			SuggestionsPayload::versions,
			SuggestionsPayload::new);

	public SuggestionsPayload {
		versions = Map.copyOf(versions);
	}

	@Override
	public CustomPacketPayload.Type<SuggestionsPayload> type() {
		return TYPE;
	}
}
