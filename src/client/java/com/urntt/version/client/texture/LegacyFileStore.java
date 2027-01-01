package com.urntt.version.client.texture;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.urntt.version.VersionMod;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The folder {@code legacy-textures} in the game's folder. It holds the textures of 1.8.9 that were found or downloaded,
 * and whether the player allows downloads, so that the player is asked only once.
 */
final class LegacyFileStore {
	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);
	private static final String FOLDER = "legacy-textures";
	private static final String CHOICE_FILE = "download.json";

	/** What the file about downloads contains. */
	private record Choice(@Nullable Boolean download) {
	}

	private final Path root;
	private final Path files;
	/** The files that are there and were checked. Downloads add to it from their own threads. */
	private final Map<LegacyFile, byte[]> present = new ConcurrentHashMap<>();

	LegacyFileStore(final Path gameFolder, final String version) {
		this.root = gameFolder.resolve(FOLDER);
		this.files = this.root.resolve(version);
	}

	private Path pathOf(final LegacyFile file) {
		return this.files.resolve(file.name() + ".png");
	}

	boolean has(final LegacyFile file) {
		return this.present.containsKey(file);
	}

	/** The content of a file that is there. */
	byte[] get(final LegacyFile file) {
		return this.present.get(file);
	}

	/** Checks whether {@code file} is in the folder already. */
	boolean lookUp(final LegacyFile file) {
		Path path = this.pathOf(file);
		try {
			if (Files.isRegularFile(path)) {
				byte[] content = Files.readAllBytes(path);
				if (file.matches(content)) {
					this.present.put(file, content);
				}
			}
		} catch (IOException e) {
			LOGGER.warn("Could not read {}", path, e);
		}
		return this.has(file);
	}

	/** Saves {@code file}, whose content was checked. */
	void save(final LegacyFile file, final byte[] content) throws IOException {
		Path path = this.pathOf(file);
		Files.createDirectories(path.getParent());
		// Another game may use the folder at the same time, so the file appears under its name only when it is whole.
		Path written = Files.createTempFile(path.getParent(), "download", null);
		try {
			Files.write(written, content);
			Files.move(written, path, StandardCopyOption.REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(written);
		}
		this.present.put(file, content);
	}

	/** Whether the player allows downloads, or nothing if they have not been asked. */
	Optional<Boolean> downloadChoice() {
		Path path = this.root.resolve(CHOICE_FILE);
		if (!Files.isRegularFile(path)) {
			return Optional.empty();
		}
		try {
			Choice choice = new Gson().fromJson(Files.readString(path), Choice.class);
			return Optional.ofNullable(choice).map(Choice::download);
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Could not read {}, so the player is asked again", path, e);
			return Optional.empty();
		}
	}

	void setDownloadChoice(final boolean download) {
		try {
			Files.createDirectories(this.root);
			Files.writeString(this.root.resolve(CHOICE_FILE), new Gson().toJson(new Choice(download)));
		} catch (IOException e) {
			LOGGER.error("Could not save the choice about downloads", e);
		}
	}
}
