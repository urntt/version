package com.urntt.version.mixin.light;

import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.feature.Features;
import com.urntt.version.light.ServerRelighting;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * {@link Features#WATER_LIGHT}: vanilla only sends changed light to players who do not see what is around it, as others work it
 * out from the blocks that change. Here none do.
 */
@Mixin(ChunkHolder.class)
public abstract class ChunkHolderMixin {
	@ModifyArg(method = "broadcastChanges", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/server/level/ChunkHolder$PlayerProvider;getPlayers(Lnet/minecraft/world/level/ChunkPos;Z)Ljava/util/List;"))
	private boolean version$sendToAll(final boolean isOnlyBorder, @Local(argsOnly = true) final LevelChunk chunk) {
		return isOnlyBorder && !ServerRelighting.isSending(chunk.getLevel());
	}
}
