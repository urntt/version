package com.urntt.version.client.texture;

/** How a part of a picture is turned before it is put into another one. */
enum Turn {
	NONE,
	MIRRORED,
	HALF,
	/** The upper edge becomes the right one, and the left one the upper one. Only for squares. */
	QUARTER,
	/** The upper edge becomes the right one, and the left one the lower one. Only for squares. */
	QUARTER_MIRRORED;

	/** The color that comes to the place {@code x}, {@code y} of the turned {@code part}. */
	int from(final Picture source, final Area part, final int x, final int y) {
		int right = part.x() + part.width() - 1;
		int bottom = part.y() + part.height() - 1;
		return switch (this) {
			case NONE -> source.get(part.x() + x, part.y() + y);
			case MIRRORED -> source.get(right - x, part.y() + y);
			case HALF -> source.get(right - x, bottom - y);
			case QUARTER -> source.get(part.x() + y, bottom - x);
			case QUARTER_MIRRORED -> source.get(right - y, bottom - x);
		};
	}
}
