package com.urntt.version.network;

import com.urntt.version.VersionMod;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Serverbound: what a client of an older release has of this one's content, by the names that this release gives them.
 * The client's answer to {@link com.urntt.version.older.ContentMessage.Question}.
 */
public record KnownContentPayload(List<String> entities, List<String> sounds, List<String> effects, List<String> blocks) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<KnownContentPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "content"));
	private static final int MOST_NAMES = 1024;
	private static final int LONGEST_NAME = 100;
	private static final StreamCodec<ByteBuf, List<String>> NAMES =
			ByteBufCodecs.stringUtf8(LONGEST_NAME).apply(ByteBufCodecs.list(MOST_NAMES));
	public static final StreamCodec<ByteBuf, KnownContentPayload> CODEC = StreamCodec.composite(
			NAMES, KnownContentPayload::entities,
			NAMES, KnownContentPayload::sounds,
			NAMES, KnownContentPayload::effects,
			NAMES, KnownContentPayload::blocks,
			KnownContentPayload::new);

	@Override
	public CustomPacketPayload.Type<KnownContentPayload> type() {
		return TYPE;
	}
}
