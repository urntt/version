package com.urntt.version.client.texture;

import com.google.gson.Gson;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

/** The textures of 1.8.9 that the mod uses, which it does not contain, and where Mojang's server has the client with them. */
final class LegacyFileList {
	private static final String FILE = "/assets/version/legacy_textures.json";

	/** The list as {@code updateLegacyTextures} writes it. */
	private record Content(String minecraft, String client, Map<String, Place> files) {
	}

	private record Place(String sha1, int size, int offset, int compressed) {
	}

	private final String version;
	private final URI client;
	private final Map<String, LegacyFile> files = new TreeMap<>();

	private LegacyFileList(final Content content, final URI client) {
		this.version = content.minecraft();
		this.client = client;
		content.files().forEach((name, place) ->
				this.files.put(name, new LegacyFile(name, place.sha1(), place.size(), place.offset(), place.compressed())));
	}

	/** The list in the mod's jar. */
	static LegacyFileList load() {
		Content content = read();
		return new LegacyFileList(content, URI.create(content.client()));
	}

	/** The same files on another server. */
	static LegacyFileList on(final URI client) {
		return new LegacyFileList(read(), client);
	}

	private static Content read() {
		try (Reader reader = new InputStreamReader(LegacyFileList.class.getResourceAsStream(FILE), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, Content.class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	String version() {
		return this.version;
	}

	URI client() {
		return this.client;
	}

	LegacyFile get(final String name) {
		LegacyFile file = this.files.get(name);
		if (file == null) {
			throw new IllegalArgumentException(FILE + " does not have " + name);
		}
		return file;
	}

	Collection<LegacyFile> all() {
		return this.files.values();
	}
}
