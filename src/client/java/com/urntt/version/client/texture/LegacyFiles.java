package com.urntt.version.client.texture;

import com.urntt.version.VersionMod;
import java.io.IOException;
import java.net.Proxy;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The textures of 1.8.9 that 26.4.1 does not have itself. They come from the player's own copy of 1.8.9 or, once the
 * player allows it, from Mojang's server.
 */
public final class LegacyFiles {
	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);

	private final LegacyFileList list;
	private final LegacyFileStore store;
	private final LocalGame local;
	private final MojangServer server;
	/** Whether the player was asked since the game started, so that one who puts it off is not asked all the time. */
	private boolean asked;
	private @Nullable Download download;

	/**
	 * @param game the game's folder, where the textures are kept
	 * @param local where the player's own copy may be
	 * @param proxy the proxy the launcher started the game with, or {@link Proxy#NO_PROXY} for the system's settings
	 */
	LegacyFiles(final LegacyFileList list, final Path game, final LocalGame local, final Supplier<Proxy> proxy) {
		this.list = list;
		this.store = new LegacyFileStore(game, list.version());
		this.local = local;
		this.server = new MojangServer(list.client(), proxy);
		this.findLocally();
	}

	/** Reads the files from the folder, and copies those it lacks from the player's own copy of 1.8.9. */
	public void findLocally() {
		List<LegacyFile> lacking = this.list.all().stream().filter(file -> !this.store.has(file) && !this.store.lookUp(file)).toList();
		if (lacking.isEmpty()) {
			return;
		}
		Map<LegacyFile, byte[]> found = this.local.find(lacking);
		try {
			this.save(found);
		} catch (IOException e) {
			LOGGER.warn("Could not copy the textures of 1.8.9", e);
		}
		LOGGER.info("Took {} textures from the installed Minecraft {}, {} of {} are missing", found.size(), this.list.version(),
				this.missing().size(), this.total());
	}

	private void save(final Map<LegacyFile, byte[]> contents) throws IOException {
		for (Map.Entry<LegacyFile, byte[]> file : contents.entrySet()) {
			this.store.save(file.getKey(), file.getValue());
		}
	}

	/** The content of the texture {@code name} of 1.8.9, or nothing while it is missing. */
	Optional<byte[]> find(final String name) {
		LegacyFile file = this.list.get(name);
		return this.store.has(file) ? Optional.of(this.store.get(file)) : Optional.empty();
	}

	/** The files that are neither in the folder nor in an installed copy of 1.8.9. */
	List<LegacyFile> missing() {
		return this.list.all().stream().filter(file -> !this.store.has(file)).toList();
	}

	/** How many of the files are there. */
	public int present() {
		return this.total() - this.missing().size();
	}

	/** How many files the features use. */
	public int total() {
		return this.list.all().size();
	}

	String version() {
		return this.list.version();
	}

	/** Whether the player should now see the screen about the files: some are missing, and downloads are not declined. */
	boolean shouldAsk() {
		return !this.asked && !this.missing().isEmpty() && this.store.downloadChoice().orElse(true);
	}

	/** Whether the player has allowed downloads. */
	boolean isAllowed() {
		return this.store.downloadChoice().orElse(false);
	}

	void setAsked() {
		this.asked = true;
	}

	/** Remembers the player's choice. */
	public void allow(final boolean allowed) {
		this.store.setDownloadChoice(allowed);
	}

	/** Starts to download the missing files, or returns the download that is running. */
	Download startDownload() {
		if (this.download == null || this.download.isOver()) {
			this.download = Download.start(MojangServer.group(this.missing()), files -> this.save(this.server.download(files)));
		}
		return this.download;
	}
}
