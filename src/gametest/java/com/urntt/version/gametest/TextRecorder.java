package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.util.FormattedCharSequence;

/** The texts the test-only {@code GuiTextRecorderMixin} records. */
public final class TextRecorder {
	private static final ConcurrentLinkedQueue<Text> TEXTS = new ConcurrentLinkedQueue<>();

	private TextRecorder() {
	}

	/** A text drawn from {@code x} and {@code y} in the GUI's scaled pixels. */
	record Text(String string, int x, int y) {
	}

	public static void record(final FormattedCharSequence text, final int x, final int y) {
		StringBuilder string = new StringBuilder();
		text.accept((position, style, codePoint) -> {
			string.appendCodePoint(codePoint);
			return true;
		});
		TEXTS.add(new Text(string.toString(), x, y));
	}

	static void clear() {
		TEXTS.clear();
	}

	/** Where {@code string} was drawn since {@link #clear()}. */
	static List<Text> drawn(final String string) {
		return TEXTS.stream().filter(text -> text.string().equals(string)).distinct().toList();
	}
}
