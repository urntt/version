package com.urntt.version.client.texture;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * A texture of 1.8.9: what its content has to be, and where it is in the client's jar.
 *
 * @param name the path below {@code assets/minecraft/textures}, without the file extension
 * @param offset where the compressed content starts in the jar
 * @param compressed how many bytes the compressed content has
 */
record LegacyFile(String name, String sha1, int size, int offset, int compressed) {
	/** The file's name in the client's jar. */
	String jarEntry() {
		return "assets/minecraft/textures/" + this.name + ".png";
	}

	int end() {
		return this.offset + this.compressed;
	}

	/** Whether {@code content} is exactly this file. */
	boolean matches(final byte[] content) {
		try {
			return content.length == this.size
					&& HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(content)).equals(this.sha1);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException("Every Java platform has SHA-1", e);
		}
	}
}
