package com.urntt.version.client.texture;

import java.util.Arrays;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A texture that 26.4.1's own pack with older textures does not have as 1.8.9 had it.
 *
 * @param animation the texture of that pack whose description of the animation this one takes, or {@code null} if it stands still
 * @param legacy the textures of 1.8.9 that it is made of
 * @param art the textures of that pack that it is made of besides
 * @param painter puts it together, or {@code null} if it is the one texture of 1.8.9 as it is
 */
record LegacyPicture(@Nullable String animation, List<String> legacy, List<String> art, @Nullable Painter painter) {
	/** Puts a texture together from pictures. */
	@FunctionalInterface
	interface Painter {
		/** @param sources the pictures of {@link #legacy}, and after them those of {@link #art} */
		Picture paint(List<Picture> sources);
	}

	static LegacyPicture copy(final String legacy) {
		return new LegacyPicture(null, List.of(legacy), List.of(), null);
	}

	/** @param animation the texture of Programmer Art that is animated as this one should be */
	static LegacyPicture animated(final String legacy, final String animation) {
		return new LegacyPicture(animation, List.of(legacy), List.of(), null);
	}

	static LegacyPicture painted(final Painter painter, final String... legacy) {
		return new LegacyPicture(null, Arrays.asList(legacy), List.of(), painter);
	}

	static LegacyPicture over(final String art, final Painter painter, final String... legacy) {
		return new LegacyPicture(null, Arrays.asList(legacy), List.of(art), painter);
	}
}
