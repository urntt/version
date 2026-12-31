package com.urntt.version.light;

import com.urntt.version.mixin.light.ChunkMapInvoker;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLevelEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/** {@link Relighting} on the server, whose light engine works on another thread. */
public final class ServerRelighting extends Relighting {
	private static final int BLOCKS_PER_TICK = 4096;
	/** By when the light engine has told the chunks what has changed. */
	private static final int SENDING_TICKS = 20;

	private static final Map<ServerLevel, ServerRelighting> LEVELS = new HashMap<>();

	private final ServerLevel level;
	private int sendingTicks;

	private ServerRelighting(final ServerLevel level) {
		super(level);
		this.level = level;
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> LEVELS.computeIfAbsent(level, ServerRelighting::new).tick());
		ServerLevelEvents.UNLOAD.register((server, level) -> LEVELS.remove(level));
	}

	/** Whether light changes in {@code level} that players do not know about. */
	public static boolean isSending(final Level level) {
		return LEVELS.get(level) instanceof ServerRelighting relighting && relighting.sendingTicks > 0;
	}

	private void tick() {
		this.tick(this.level.getServer().getPlayerList().getViewDistance(), BLOCKS_PER_TICK);
		this.sendingTicks = this.isBusy() ? SENDING_TICKS : Math.max(0, this.sendingTicks - 1);
	}

	/** Only chunks that tick tell players what has changed. */
	@Override
	protected @Nullable LevelChunk chunkAt(final int x, final int z) {
		ChunkHolder holder = ((ChunkMapInvoker) this.level.getChunkSource().chunkMap).version$holder(ChunkPos.pack(x, z));
		return holder == null ? null : holder.getTickingChunk();
	}

	@Override
	protected CompletableFuture<?> whenLit(final LevelChunk chunk) {
		return this.level.getChunkSource().getLightEngine().waitForPendingTasks(chunk.getPos().x(), chunk.getPos().z());
	}
}
