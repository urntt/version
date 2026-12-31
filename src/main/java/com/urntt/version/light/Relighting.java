package com.urntt.version.light;

import com.urntt.version.feature.Features;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jspecify.annotations.Nullable;

/**
 * Works out the light of the chunks around players again whose light was made with the other version of
 * {@link Features#WATER_LIGHT}: after the version has changed, or because they were saved or sent with it. The light engine
 * takes some milliseconds for each chunk, so it gets them one after the other.
 */
public abstract class Relighting {
	/** How often to look for such chunks while there are none. */
	private static final int SEARCH_TICKS = 20;

	private final Level level;
	private final Deque<LevelChunk> waiting = new ArrayDeque<>();
	private @Nullable ChunkRelight current;
	/** The chunk whose light has been worked out once {@link #pending} is done. */
	private @Nullable LevelChunk finished;
	private CompletableFuture<?> pending = CompletableFuture.completedFuture(null);
	private int ticks;

	protected Relighting(final Level level) {
		this.level = level;
	}

	/** The chunk at {@code x} and {@code z} if its light can change. */
	protected abstract @Nullable LevelChunk chunkAt(int x, int z);

	/** Done when the light engine has done everything it was told about {@code chunk}. */
	protected abstract CompletableFuture<?> whenLit(LevelChunk chunk);

	public Level level() {
		return this.level;
	}

	/** Whether there are chunks left to do. */
	protected boolean isBusy() {
		return this.current != null || this.finished != null || !this.waiting.isEmpty();
	}

	/**
	 * Goes on with the chunks up to {@code reach} chunks away from players.
	 *
	 * @param blocks after how many blocks to stop for this tick
	 */
	public void tick(final int reach, final int blocks) {
		if (!this.pending.isDone()) {
			return;
		}
		if (WaterLight.isOlder(this.level) != WaterLight.shouldBeOlder(this.level)) {
			this.changeVersion(reach);
		}
		if (this.finished != null) {
			WaterLight.setOlderLight(this.finished, WaterLight.isOlder(this.level));
			this.finished = null;
		}
		if (this.current == null && this.waiting.isEmpty()) {
			if (this.ticks++ % SEARCH_TICKS != 0) {
				return;
			}
			this.search(reach);
		}
		if (this.current == null) {
			this.current = this.next();
		}
		if (this.current == null) {
			return;
		}
		int done = 0;
		while (done < blocks && !this.current.isDone()) {
			done += this.current.step();
		}
		if (this.current.isDone()) {
			this.finished = this.current.chunk();
			this.current = null;
		}
		if (done > 0) {
			this.pending = this.whenLit(this.finished == null ? this.current.chunk() : this.finished);
		}
	}

	/**
	 * Starts over with the other version, now that the light engine has nothing left to do for the last one. Even a chunk that
	 * had the light of this version before may have got some of the other one since, so all of them have to be done.
	 */
	private void changeVersion(final int reach) {
		this.current = null;
		this.finished = null;
		this.waiting.clear();
		this.ticks = 0;
		boolean isOlder = WaterLight.shouldBeOlder(this.level);
		((WaterLitLevel) this.level).version$setOlderWater(isOlder);
		for (Player player : this.level.players()) {
			this.around(player, reach).forEach(chunk -> WaterLight.setOlderLight(chunk, !isOlder));
		}
	}

	private @Nullable ChunkRelight next() {
		LevelChunk chunk;
		while ((chunk = this.waiting.poll()) != null) {
			ChunkPos pos = chunk.getPos();
			if (this.chunkAt(pos.x(), pos.z()) == chunk && this.isPossible(chunk)) {
				return new ChunkRelight(this.level, chunk);
			}
		}
		return null;
	}

	/** Whether the light of {@code chunk} is of the other version, and everything it reaches is there. */
	private boolean isPossible(final LevelChunk chunk) {
		if (WaterLight.hasOlderLight(chunk) == WaterLight.isOlder(this.level)) {
			return false;
		}
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z <= 1; z++) {
				if (this.chunkAt(chunk.getPos().x() + x, chunk.getPos().z() + z) == null) {
					return false;
				}
			}
		}
		return true;
	}

	/** Finds the chunks to do, the nearest ones first. */
	private void search(final int reach) {
		for (Player player : this.level.players()) {
			ChunkPos center = player.chunkPosition();
			List<LevelChunk> around = this.around(player, reach);
			around.removeIf(chunk -> !this.isPossible(chunk));
			around.sort(Comparator.comparingInt(chunk -> chunk.getPos().getChessboardDistance(center)));
			this.waiting.addAll(around);
		}
	}

	private List<LevelChunk> around(final Player player, final int reach) {
		ChunkPos center = player.chunkPosition();
		List<LevelChunk> around = new ArrayList<>();
		for (int x = center.x() - reach; x <= center.x() + reach; x++) {
			for (int z = center.z() - reach; z <= center.z() + reach; z++) {
				LevelChunk chunk = this.chunkAt(x, z);
				if (chunk != null) {
					around.add(chunk);
				}
			}
		}
		return around;
	}
}
