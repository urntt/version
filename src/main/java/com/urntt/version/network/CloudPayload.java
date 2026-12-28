package com.urntt.version.network;

import com.urntt.version.VersionMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Clientbound: the cloud of a lingering potion, which 1.8.9 has no entity for. Only sent to clients of older releases
 * with the mod's edition for them, which draws it. A radius of 0 means that it is gone.
 *
 * @param radiusPerTick what the client adds to the radius in each tick until it is told more
 * @param color         red, green, and blue
 * @param isWaiting     whether the cloud has not spread yet
 */
public record CloudPayload(int id, Vec3 position, float radius, float radiusPerTick, int color, boolean isWaiting) implements CustomPacketPayload {
	public static final CustomPacketPayload.Type<CloudPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "cloud"));
	public static final StreamCodec<FriendlyByteBuf, CloudPayload> CODEC = StreamCodec.of(CloudPayload::write, CloudPayload::read);

	/** Tells that the cloud is gone. */
	public static CloudPayload gone(final int id) {
		return new CloudPayload(id, Vec3.ZERO, 0.0F, 0.0F, 0, false);
	}

	private static void write(final FriendlyByteBuf buffer, final CloudPayload payload) {
		buffer.writeVarInt(payload.id);
		buffer.writeDouble(payload.position.x);
		buffer.writeDouble(payload.position.y);
		buffer.writeDouble(payload.position.z);
		buffer.writeFloat(payload.radius);
		buffer.writeFloat(payload.radiusPerTick);
		buffer.writeInt(payload.color);
		buffer.writeBoolean(payload.isWaiting);
	}

	private static CloudPayload read(final FriendlyByteBuf buffer) {
		return new CloudPayload(buffer.readVarInt(), new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()),
				buffer.readFloat(), buffer.readFloat(), buffer.readInt(), buffer.readBoolean());
	}

	@Override
	public CustomPacketPayload.Type<CloudPayload> type() {
		return TYPE;
	}
}
