package com.urntt.version.network;

import com.urntt.version.VersionMod;
import com.urntt.version.older.ContentMessage;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Clientbound: one of the things that ViaVersion and its family cannot tell a client of an older release. Only sent to
 * those with the mod's edition for 1.8.9 that adds newer content, which reads the same bytes.
 */
public record ContentPayload(ContentMessage message) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<ContentPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "content"));
	public static final StreamCodec<FriendlyByteBuf, ContentPayload> CODEC =
			StreamCodec.of((buffer, payload) -> ContentMessage.write(buffer, payload.message), buffer -> new ContentPayload(ContentMessage.read(buffer)));

	@Override
	public CustomPacketPayload.Type<ContentPayload> type() {
		return TYPE;
	}
}
