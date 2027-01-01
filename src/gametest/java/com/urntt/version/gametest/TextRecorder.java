package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.stream.Collectors;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;

/** The texts the test-only {@code GuiTextRecorderMixin} records. */
public final class TextRecorder {
	private static final int COLOR = 0xFFFFFF;
	private static final ConcurrentLinkedQueue<Text> TEXTS = new ConcurrentLinkedQueue<>();
	private static final ConcurrentLinkedQueue<Look> LOOKS = new ConcurrentLinkedQueue<>();

	private TextRecorder() {
	}

	/** A text drawn from {@code x} and {@code y} in the GUI's scaled pixels. */
	record Text(String string, int x, int y) {
	}

	/** How the first letter of a text looks. */
	private record Look(String string, String look) {
	}

	public static void record(final FormattedCharSequence text, final int x, final int y, final int color, final boolean hasShadow) {
		StringBuilder string = new StringBuilder();
		StringBuilder look = new StringBuilder();
		text.accept((position, style, codePoint) -> {
			if (string.isEmpty()) {
				boolean isShaded = hasShadow && (style.getShadowColor() == null || ARGB.alpha(style.getShadowColor()) != 0);
				look.append(String.format("%06x", style.getColor() == null ? color & COLOR : style.getColor().getValue())).append(style.isItalic() ? " italic" : "")
						.append(isShaded ? " with a shadow" : "");
			}
			string.appendCodePoint(codePoint);
			return true;
		});
		TEXTS.add(new Text(string.toString(), x, y));
		LOOKS.add(new Look(string.toString(), look.toString()));
	}

	static void clear() {
		TEXTS.clear();
		LOOKS.clear();
	}

	/** Where {@code string} was drawn since {@link #clear()}. */
	static List<Text> drawn(final String string) {
		return TEXTS.stream().filter(text -> text.string().equals(string)).distinct().toList();
	}

	/** The colors {@code string} was drawn in since {@link #clear()}, and whether in italics and with a shadow. */
	static String looks(final String string) {
		return LOOKS.stream().filter(look -> look.string().equals(string)).map(Look::look).distinct().collect(Collectors.joining(", "));
	}

	/** How often {@code string} was drawn since {@link #clear()}. */
	static int count(final String string) {
		return (int) TEXTS.stream().filter(text -> text.string().equals(string)).count();
	}
}
