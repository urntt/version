package com.urntt.version.client.texture;

import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.Proxy;
import java.net.URI;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.zip.DataFormatException;
import java.util.zip.Inflater;

/**
 * Downloads single textures of 1.8.9 from where its launcher downloads the client. Of the jar, which has 8 MB, only the
 * bytes around the wanted entries are asked for.
 */
final class MojangServer {
	private static final int CONNECT_TIMEOUT_MILLIS = 15_000;
	private static final int READ_TIMEOUT_MILLIS = 30_000;
	/** How many bytes between two entries of the jar are worth downloading to save another request. */
	private static final int SMALL_GAP = 2048;

	private final URI client;
	private final Supplier<Proxy> proxy;

	/** @param proxy the proxy the launcher started the game with, or {@link Proxy#NO_PROXY} for the system's settings */
	MojangServer(final URI client, final Supplier<Proxy> proxy) {
		this.client = client;
		this.proxy = proxy;
	}

	/** The {@code files} in lists of those that are next to each other in the jar, which one request can get. */
	static List<List<LegacyFile>> group(final Collection<LegacyFile> files) {
		List<List<LegacyFile>> groups = new ArrayList<>();
		for (LegacyFile file : files.stream().sorted(Comparator.comparingInt(LegacyFile::offset)).toList()) {
			if (groups.isEmpty() || file.offset() - groups.getLast().getLast().end() > SMALL_GAP) {
				groups.add(new ArrayList<>());
			}
			groups.getLast().add(file);
		}
		return groups;
	}

	/**
	 * Downloads {@code files}, one of the lists that {@link #group} makes.
	 *
	 * @throws IOException if the server does not answer with exactly these files
	 */
	Map<LegacyFile, byte[]> download(final List<LegacyFile> files) throws IOException {
		int start = files.getFirst().offset();
		byte[] part = this.request(start, files.getLast().end() - start);
		Map<LegacyFile, byte[]> contents = new HashMap<>();
		for (LegacyFile file : files) {
			byte[] content = inflate(file, part, file.offset() - start);
			if (!file.matches(content)) {
				throw new IOException("The server's " + file.name() + " is not the expected file");
			}
			contents.put(file, content);
		}
		return contents;
	}

	private static byte[] inflate(final LegacyFile file, final byte[] part, final int start) throws IOException {
		// Entries of a jar have no zlib header.
		Inflater inflater = new Inflater(true);
		try {
			inflater.setInput(part, start, file.compressed());
			byte[] content = new byte[file.size()];
			inflater.inflate(content);
			return content;
		} catch (DataFormatException e) {
			throw new IOException("The server's " + file.name() + " is damaged", e);
		} finally {
			inflater.end();
		}
	}

	private byte[] request(final int start, final int length) throws IOException {
		URL url = this.client.toURL();
		Proxy proxy = this.proxy.get();
		HttpURLConnection connection = (HttpURLConnection) (proxy == Proxy.NO_PROXY ? url.openConnection() : url.openConnection(proxy));
		connection.setConnectTimeout(CONNECT_TIMEOUT_MILLIS);
		connection.setReadTimeout(READ_TIMEOUT_MILLIS);
		connection.setUseCaches(false);
		connection.setRequestProperty("Range", "bytes=" + start + "-" + (start + length - 1));
		int status = connection.getResponseCode();
		if (status != HttpURLConnection.HTTP_PARTIAL) {
			connection.disconnect();
			throw new IOException("The server " + url.getHost() + " answered with the status " + status);
		}
		try (InputStream stream = connection.getInputStream()) {
			byte[] content = stream.readNBytes(length);
			if (content.length != length) {
				throw new IOException("The server " + url.getHost() + " sent too little");
			}
			return content;
		}
	}
}
