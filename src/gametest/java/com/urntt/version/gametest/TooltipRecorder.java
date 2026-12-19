package com.urntt.version.gametest;

import org.jspecify.annotations.Nullable;

/**
 * Remembers where vanilla last drew a tooltip, so tests can check that it fits the window. Filled by
 * {@code GuiGraphicsExtractorMixin} on the render thread.
 */
public final class TooltipRecorder {
	/** Vanilla draws a tooltip's frame this many GUI pixels around its text ({@code TooltipRenderUtil}). */
	public static final int FRAME = 3;

	private static volatile @Nullable Drawn last;

	private TooltipRecorder() {
	}

	public static void record(final int x, final int y, final int width, final int height, final int screenWidth,
			final int screenHeight) {
		last = new Drawn(x, y, width, height, screenWidth, screenHeight);
	}

	public static void clear() {
		last = null;
	}

	public static @Nullable Drawn last() {
		return last;
	}

	/**
	 * A drawn tooltip: the text rectangle and the size of the screen, in GUI pixels.
	 */
	public record Drawn(int x, int y, int width, int height, int screenWidth, int screenHeight) {
		/** Whether the tooltip, frame included, lies inside the screen. */
		public boolean fits() {
			return this.x - FRAME >= 0 && this.y - FRAME >= 0 && this.x + this.width + FRAME <= this.screenWidth
					&& this.y + this.height + FRAME <= this.screenHeight;
		}
	}
}
