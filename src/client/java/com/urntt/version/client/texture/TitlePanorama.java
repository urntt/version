package com.urntt.version.client.texture;

import java.util.List;
import java.util.stream.IntStream;

/**
 * The landscape behind 1.8.9's title, whose six pictures are the faces of a cube around the camera. 1.8.9 blurs what it
 * draws of them: it takes the mean of three pixels next to each other, seven times, turned by a quarter each time. Here
 * the faces themselves are blurred as much instead, which reaches over their edges.
 */
final class TitlePanorama {
	/** The names of the faces, which are the same in both releases. */
	static final List<String> FACES = IntStream.range(0, 6).mapToObj(face -> "gui/title/background/panorama_" + face).toList();
	/** How far 1.8.9's blur spreads a point, as the standard deviation in pixels of a face in front of the camera. */
	private static final double BLUR = 2.6;
	private static final int REACH = 8;
	private static final int CHANNELS = 3;

	private final List<Picture> faces;
	private final int size;

	TitlePanorama(final List<Picture> faces) {
		this.faces = faces;
		this.size = faces.getFirst().width();
	}

	Picture blurred(final int face) {
		double[] weights = new double[2 * REACH + 1];
		double sum = 0.0;
		for (int i = -REACH; i <= REACH; i++) {
			weights[i + REACH] = Math.exp(-i * i / (2.0 * BLUR * BLUR));
			sum += weights[i + REACH];
		}
		int wide = this.size + 2 * REACH;
		// First along the rows, for some more of them than the face has, and then along the columns.
		double[][][] rows = new double[wide][this.size][CHANNELS];
		for (int y = 0; y < wide; y++) {
			for (int x = 0; x < wide; x++) {
				int color = this.color(face, x - REACH, y - REACH);
				for (int to = Math.max(0, x - 2 * REACH); to <= Math.min(this.size - 1, x); to++) {
					add(rows[y][to], color, weights[x - to] / sum);
				}
			}
		}
		Picture picture = new Picture(this.size, this.size);
		for (int y = 0; y < this.size; y++) {
			for (int x = 0; x < this.size; x++) {
				int color = 0xFF;
				for (int channel = 0; channel < CHANNELS; channel++) {
					double value = 0.0;
					for (int i = 0; i < weights.length; i++) {
						value += rows[y + i][x][channel] * weights[i] / sum;
					}
					color = color << 8 | (int) Math.round(value);
				}
				picture.set(x, y, color);
			}
		}
		return picture;
	}

	private static void add(final double[] channels, final int color, final double weight) {
		for (int channel = 0; channel < CHANNELS; channel++) {
			channels[channel] += (color >> 8 * (CHANNELS - 1 - channel) & 0xFF) * weight;
		}
	}

	/** The color at a pixel of {@code face}, or of the one next to it if the pixel is beyond its edge. */
	private int color(final int face, final int x, final int y) {
		if (x >= 0 && x < this.size && y >= 0 && y < this.size) {
			return this.faces.get(face).get(x, y);
		}
		double right = (2 * x + 1.0) / this.size - 1.0;
		double down = (2 * y + 1.0) / this.size - 1.0;
		return switch (face) {
			case 0 -> this.towards(right, down, 1.0);
			case 1 -> this.towards(1.0, down, -right);
			case 2 -> this.towards(-right, down, -1.0);
			case 3 -> this.towards(-1.0, down, right);
			case 4 -> this.towards(right, -1.0, down);
			default -> this.towards(right, 1.0, -down);
		};
	}

	/** The color in a direction from the camera. */
	private int towards(final double x, final double y, final double z) {
		double across = Math.max(Math.abs(x), Math.abs(z));
		if (Math.abs(y) > across) {
			return y < 0.0 ? this.at(4, x / -y, z / -y) : this.at(5, x / y, -z / y);
		}
		if (Math.abs(z) >= Math.abs(x)) {
			return z > 0.0 ? this.at(0, x / z, y / z) : this.at(2, -x / -z, y / -z);
		}
		return x > 0.0 ? this.at(1, -z / x, y / x) : this.at(3, z / -x, y / -x);
	}

	private int at(final int face, final double right, final double down) {
		return this.faces.get(face).get(this.pixel(right), this.pixel(down));
	}

	private int pixel(final double place) {
		return Math.clamp((int) ((place + 1.0) / 2.0 * this.size), 0, this.size - 1);
	}

	/** What 1.8.9 draws over the landscape: white that fades from the upper edge on, and then black from the lower one on. */
	static Picture shade(final int width, final int height) {
		Picture picture = new Picture(width, height);
		for (int y = 0; y < height; y++) {
			double down = (y + 0.5) / height;
			double white = 128.0 / 255.0 * (1.0 - down);
			double black = 128.0 / 255.0 * down;
			double alpha = 1.0 - (1.0 - white) * (1.0 - black);
			int gray = (int) Math.round(255.0 * white * (1.0 - black) / alpha);
			int color = (int) Math.round(255.0 * alpha) << 24 | gray << 16 | gray << 8 | gray;
			for (int x = 0; x < width; x++) {
				picture.set(x, y, color);
			}
		}
		return picture;
	}
}
