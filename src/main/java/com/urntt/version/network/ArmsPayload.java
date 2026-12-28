package com.urntt.version.network;

import com.urntt.version.VersionMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/**
 * Clientbound: how another player acts with their arms, for clients of older releases with the mod's edition for them.
 * 1.8.9 knows neither an offhand nor left-handed players. What the offhand holds comes in a packet of the game, which
 * ViaVersion translates: that of the main hand, for the entity number {@code -1 - entityId}, which no entity has.
 *
 * @param flags the sum of {@link #LEFT_HANDED}, {@link #SWINGS_OFFHAND}, and {@link #USES_OFFHAND}
 */
public record ArmsPayload(int entityId, byte flags) implements CustomPacketPayload {
	public static final int LEFT_HANDED = 1;
	public static final int SWINGS_OFFHAND = 2;
	public static final int USES_OFFHAND = 4;
	public static final CustomPacketPayload.Type<ArmsPayload> TYPE =
			new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "arms"));
	public static final StreamCodec<ByteBuf, ArmsPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, ArmsPayload::entityId,
			ByteBufCodecs.BYTE, ArmsPayload::flags,
			ArmsPayload::new);

	@Override
	public CustomPacketPayload.Type<ArmsPayload> type() {
		return TYPE;
	}
}
