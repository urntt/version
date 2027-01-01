package com.urntt.version.client.texture;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.CRC32;
import java.util.zip.DeflaterOutputStream;

/** A picture in memory, whose colors are ARGB. */
final class Picture {
	private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
	private static final int BITS = 8;
	private static final int RGB_WITH_ALPHA = 6;

	private final int width;
	private final int height;
	private final int[] colors;

	/** A picture that is transparent everywhere. */
	Picture(final int width, final int height) {
		this(width, height, new int[width * height]);
	}

	private Picture(final int width, final int height, final int[] colors) {
		this.width = width;
		this.height = height;
		this.colors = colors;
	}

	static Picture read(final InputStream stream) throws IOException {
		try (NativeImage image = NativeImage.read(stream)) {
			return new Picture(image.getWidth(), image.getHeight(), image.getPixels());
		}
	}

	int width() {
		return this.width;
	}

	int height() {
		return this.height;
	}

	Area whole() {
		return new Area(0, 0, this.width, this.height);
	}

	int get(final int x, final int y) {
		return this.colors[y * this.width + x];
	}

	void set(final int x, final int y, final int color) {
		this.colors[y * this.width + x] = color;
	}

	Picture copy() {
		return new Picture(this.width, this.height, this.colors.clone());
	}

	/** Puts {@code part} of {@code source} with its turned upper left corner to {@code x}, {@code y}, over what is there. */
	Picture put(final Picture source, final Area part, final int x, final int y, final Turn turn) {
		for (int row = 0; row < part.height(); row++) {
			for (int column = 0; column < part.width(); column++) {
				int color = turn.from(source, part, column, row);
				if (color >>> 24 != 0) {
					this.set(x + column, y + row, color);
				}
			}
		}
		return this;
	}

	Picture put(final Picture source, final Area part, final int x, final int y) {
		return this.put(source, part, x, y, Turn.NONE);
	}

	Picture clear(final Area part) {
		for (int y = part.y(); y < part.y() + part.height(); y++) {
			for (int x = part.x(); x < part.x() + part.width(); x++) {
				this.set(x, y, 0);
			}
		}
		return this;
	}

	byte[] toPng() {
		try {
			ByteArrayOutputStream pixels = new ByteArrayOutputStream();
			try (DataOutputStream rows = new DataOutputStream(new DeflaterOutputStream(pixels))) {
				for (int y = 0; y < this.height; y++) {
					// The row is not filtered.
					rows.writeByte(0);
					for (int x = 0; x < this.width; x++) {
						rows.writeInt(Integer.rotateLeft(this.get(x, y), 8));
					}
				}
			}
			ByteArrayOutputStream header = new ByteArrayOutputStream();
			DataOutputStream fields = new DataOutputStream(header);
			fields.writeInt(this.width);
			fields.writeInt(this.height);
			fields.write(new byte[] {BITS, RGB_WITH_ALPHA, 0, 0, 0});
			ByteArrayOutputStream file = new ByteArrayOutputStream();
			DataOutputStream chunks = new DataOutputStream(file);
			chunks.write(PNG);
			writeChunk(chunks, "IHDR", header.toByteArray());
			writeChunk(chunks, "IDAT", pixels.toByteArray());
			writeChunk(chunks, "IEND", new byte[0]);
			return file.toByteArray();
		} catch (IOException e) {
			throw new IllegalStateException("Arrays in memory always accept bytes", e);
		}
	}

	private static void writeChunk(final DataOutputStream chunks, final String type, final byte[] content) throws IOException {
		byte[] name = type.getBytes(StandardCharsets.US_ASCII);
		CRC32 check = new CRC32();
		check.update(name);
		check.update(content);
		chunks.writeInt(content.length);
		chunks.write(name);
		chunks.write(content);
		chunks.writeInt((int) check.getValue());
	}
}
