package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

/** The rectangles the test-only {@code GuiFillRecorderMixin} records. */
public final class FillRecorder {
	private static final ConcurrentLinkedQueue<Fill> FILLS = new ConcurrentLinkedQueue<>();

	private FillRecorder() {
	}

	/** A rectangle from {@code x0}, {@code y0} to {@code x1}, {@code y1} in the GUI's scaled pixels, and its color. */
	record Fill(int x0, int y0, int x1, int y1, int color) {
	}

	public static void record(final int x0, final int y0, final int x1, final int y1, final int color) {
		FILLS.add(new Fill(x0, y0, x1, y1, color));
	}

	static void clear() {
		FILLS.clear();
	}

	/** The different rectangles filled since {@link #clear()} that start at {@code x0} and {@code y0}, in order. */
	static List<Fill> at(final int x0, final int y0) {
		return FILLS.stream().filter(fill -> fill.x0() == x0 && fill.y0() == y0).distinct().toList();
	}

	/** The different rectangles filled since {@link #clear()} that start at {@code x0}, in order. */
	static List<Fill> from(final int x0) {
		return FILLS.stream().filter(fill -> fill.x0() == x0).distinct().toList();
	}
}
