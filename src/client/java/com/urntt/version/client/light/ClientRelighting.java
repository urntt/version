package com.urntt.version.client.light;

import com.urntt.version.light.Relighting;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.jspecify.annotations.Nullable;

/**
 * {@link Relighting} on the client. It is needed where the player does not follow the server, or the server does not have the
 * mod: any other server sends the light that the player wants to see, as soon as it has it.
 */
public final class ClientRelighting extends Relighting {
	/** The light engine works on the thread that draws. */
	private static final int BLOCKS_PER_TICK = 1024;

	private static @Nullable ClientRelighting relighting;

	private ClientRelighting(final ClientLevel level) {
		super(level);
	}

	/** Called after each client tick. */
	public static void tick(final Minecraft minecraft) {
		ClientLevel level = minecraft.level;
		if (level == null) {
			relighting = null;
			return;
		}
		if (relighting == null || relighting.level() != level) {
			relighting = new ClientRelighting(level);
		}
		relighting.tick(minecraft.options.getEffectiveRenderDistance(), BLOCKS_PER_TICK);
	}

	@Override
	protected @Nullable LevelChunk chunkAt(final int x, final int z) {
		return this.level().getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) instanceof LevelChunk chunk ? chunk : null;
	}

	/** The light engine works on the same thread, once per frame. */
	@Override
	protected CompletableFuture<?> whenLit(final LevelChunk chunk) {
		return CompletableFuture.completedFuture(null);
	}
}
