package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.resources.Identifier;

/** The sprites the test-only {@code GuiSpriteRecorderMixin} records. */
public final class SpriteRecorder {
	private static final ConcurrentLinkedQueue<Sprite> SPRITES = new ConcurrentLinkedQueue<>();
	/** Those of which only a part may have been drawn, such as bars. */
	private static final ConcurrentLinkedQueue<Sprite> PARTS = new ConcurrentLinkedQueue<>();

	/** Parts of textures that are not sprites. */
	private static final ConcurrentLinkedQueue<Texture> TEXTURES = new ConcurrentLinkedQueue<>();

	private SpriteRecorder() {
	}

	/** A sprite drawn at {@code x} and {@code y}, {@code width} by {@code height}, in the GUI's scaled pixels. */
	record Sprite(Identifier id, int x, int y, int width, int height) {
	}

	/** A part of a texture drawn from {@code x0} and {@code y0} to {@code x1} and {@code y1}, and where the part is in the texture. */
	record Texture(Identifier id, int x0, int y0, int x1, int y1, float u0, float v0, float u1, float v1) {
	}

	public static void recordTexture(final Identifier id, final int x0, final int y0, final int x1, final int y1, final float u0, final float v0,
			final float u1, final float v1) {
		TEXTURES.add(new Texture(id, x0, y0, x1, y1, u0, v0, u1, v1));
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
		TEXTURES.clear();
	}

	/** The parts drawn since {@link #clear()} of the textures whose path starts with {@code prefix}, in the default namespace. */
	static List<Texture> drawnTextures(final String prefix) {
		return TEXTURES.stream().filter(texture -> texture.id().getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				&& texture.id().getPath().startsWith(prefix)).distinct().toList();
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
