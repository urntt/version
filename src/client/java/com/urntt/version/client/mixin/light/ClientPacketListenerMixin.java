package com.urntt.version.client.mixin.light;

import com.urntt.version.client.VersionClient;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.light.WaterLight;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#WATER_LIGHT}: the light that the server sends is of the version it follows. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Shadow
	private ClientLevel level;

	@Inject(method = "applyLightData", at = @At("RETURN"))
	private void version$noteVersion(final int x, final int z, final ClientboundLightUpdatePacketData data, final boolean isUpdate, final CallbackInfo ci) {
		if (this.level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk) {
			WaterLight.setOlderLight(chunk, VersionClient.controller().serverVersion(Features.WATER_LIGHT) == GameVersion.V1_8_9);
		}
	}
}
