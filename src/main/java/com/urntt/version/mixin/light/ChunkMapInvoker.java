package com.urntt.version.mixin.light;

import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What the server knows about a chunk. */
@Mixin(ChunkMap.class)
public interface ChunkMapInvoker {
	@Invoker("getVisibleChunkIfPresent")
	@Nullable ChunkHolder version$holder(long pos);
}
