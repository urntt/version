package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.resources.Identifier;

/** The sprites the test-only {@code GuiSpriteRecorderMixin} records. */
public final class SpriteRecorder {
	private static final ConcurrentLinkedQueue<Sprite> SPRITES = new ConcurrentLinkedQueue<>();
	/** Those of which only a part may have been drawn, such as bars. */
	private static final ConcurrentLinkedQueue<Sprite> PARTS = new ConcurrentLinkedQueue<>();

	private SpriteRecorder() {
	}

	/** A sprite drawn at {@code x} and {@code y}, {@code width} by {@code height}, in the GUI's scaled pixels. */
	record Sprite(Identifier id, int x, int y, int width, int height) {
	}

	public static void record(final Identifier id, final int x, final int y, final int width, final int height) {
		SPRITES.add(new Sprite(id, x, y, width, height));
	}

	public static void recordPart(final Identifier id, final int x, final int y, final int width, final int height) {
		PARTS.add(new Sprite(id, x, y, width, height));
	}

	static void clear() {
		SPRITES.clear();
		PARTS.clear();
	}

	/** The sprites with {@code path} in the default namespace drawn since {@link #clear()}. */
	static List<Sprite> drawn(final String path) {
		Identifier id = Identifier.withDefaultNamespace(path);
		return SPRITES.stream().filter(sprite -> sprite.id().equals(id)).distinct().toList();
	}

	/** The sprites whose path starts with {@code prefix}, in the default namespace, drawn since {@link #clear()}. */
	static List<Sprite> drawnStartingWith(final String prefix) {
		return SPRITES.stream().filter(sprite -> sprite.id().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& sprite.id().getPath().startsWith(prefix)).distinct().toList();
	}

	/** The parts of sprites whose path starts with {@code prefix}, in the default namespace, drawn since {@link #clear()}. */
	static List<Sprite> drawnParts(final String prefix) {
		return PARTS.stream().filter(sprite -> sprite.id().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& sprite.id().getPath().startsWith(prefix)).distinct().toList();
	}
}
