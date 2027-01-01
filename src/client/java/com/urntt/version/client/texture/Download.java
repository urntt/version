package com.urntt.version.client.texture;

import com.urntt.version.VersionMod;
import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A running download of several files. It works on threads of its own and saves each file as soon as it is there, so a
 * download that fails or is canceled goes on with the rest the next time.
 */
final class Download {
	/** Gets some files and saves them. */
	@FunctionalInterface
	interface Task {
		void run(List<LegacyFile> files) throws IOException;
	}

	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);
	private static final int THREADS = 4;

	private final Queue<List<LegacyFile>> left;
	private final int total;
	private final Task task;
	private final AtomicInteger done = new AtomicInteger();
	private final AtomicInteger running = new AtomicInteger(THREADS);
	private volatile boolean stopped;
	private volatile @Nullable IOException error;

	private Download(final Collection<List<LegacyFile>> files, final Task task) {
		this.left = new ConcurrentLinkedQueue<>(files);
		this.total = files.stream().mapToInt(List::size).sum();
		this.task = task;
	}

	/** @param files those that are best downloaded together in one list each */
	static Download start(final Collection<List<LegacyFile>> files, final Task task) {
		Download download = new Download(files, task);
		for (int i = 1; i <= THREADS; i++) {
			Thread.ofPlatform().daemon().name("1.8.9 textures download " + i).start(download::work);
		}
		return download;
	}

	private void work() {
		try {
			List<LegacyFile> files;
			while (!this.stopped && (files = this.left.poll()) != null) {
				this.task.run(files);
				this.done.addAndGet(files.size());
			}
		} catch (IOException e) {
			LOGGER.warn("Could not download the textures of 1.8.9", e);
			this.error = e;
			this.stopped = true;
		} finally {
			this.running.decrementAndGet();
		}
	}

	/** Stops after the files that are being downloaded right now. */
	void cancel() {
		this.stopped = true;
	}

	int done() {
		return this.done.get();
	}

	int total() {
		return this.total;
	}

	/** Whether no more files will come, because all are there, one failed, or the download was canceled. */
	boolean isOver() {
		return this.running.get() == 0;
	}

	/** Why a file could not be downloaded, or {@code null}. */
	@Nullable IOException error() {
		return this.error;
	}
}
