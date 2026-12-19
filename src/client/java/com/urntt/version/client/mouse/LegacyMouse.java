package com.urntt.version.client.mouse;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;

/**
 * The two mouse features. Vanilla reads the mouse in SDL3's relative mode while it is grabbed, which reports the
 * mouse's own movement without the system's pointer speed and acceleration.
 *
 * <ul>
 *   <li>{@link Features#MOUSE_INPUT}: 1.8.9 used LWJGL 2, which on Windows ({@code WindowsMouse}) read the cursor's
 *       position from {@code WM_MOUSEMOVE}, kept the cursor in the window, and moved it back to the window's center
 *       after each poll, once per frame. Its grab here does the same with SDL: no relative mode, a hidden cursor kept
 *       in the window, the movement taken from the cursor's positions, and the cursor moved back to the center every
 *       frame. The system's pointer settings apply, as they apply to the cursor.</li>
 *   <li>{@link Features#RAW_INPUT}: with relative mode, SDL's {@code SDL_MOUSE_RELATIVE_SYSTEM_SCALE} hint applies the
 *       system's pointer speed and acceleration to the movement too, as 1.8.9 had no raw input. SDL only has a system
 *       scale on Windows and macOS. The hint is only set once the feature was on 1.8.9.</li>
 * </ul>
 *
 * <p>Everything here runs on the render thread, like vanilla's mouse handling.
 */
public final class LegacyMouse {
	/** Whether the grab in place is 1.8.9's. */
	private static boolean warping;
	/** Whether the window kept the mouse and showed the cursor before 1.8.9's grab, to restore them. */
	private static boolean keptBefore;
	private static boolean visibleBefore;
	/** The system scale hint this class set last, or {@code null} if it never set it. */
	private static @Nullable Boolean systemScale;

	private LegacyMouse() {
	}

	/** Whether a grab now should be 1.8.9's. */
	public static boolean wantsWarping() {
		return VersionRules.clientIs(Features.MOUSE_INPUT, GameVersion.V1_8_9);
	}

	/** Whether the grab in place is 1.8.9's. */
	public static boolean isWarping() {
		return warping;
	}

	/** Grabs the mouse the way LWJGL 2 did, with the cursor at {@code (x, y)}. */
	public static void grab(final long window, final double x, final double y) {
		if (!warping) {
			keptBefore = SDLVideo.SDL_GetWindowMouseGrab(window);
			visibleBefore = SDLMouse.SDL_CursorVisible();
		}
		SDLMouse.SDL_SetWindowRelativeMouseMode(window, false);
		SDLMouse.SDL_WarpMouseInWindow(window, (float) x, (float) y);
		SDLMouse.SDL_HideCursor();
		SDLVideo.SDL_SetWindowMouseGrab(window, true);
		warping = true;
	}

	/** Moves the cursor back to {@code (x, y)} during 1.8.9's grab, and keeps it in the window. */
	public static void recenter(final long window, final double x, final double y) {
		SDLMouse.SDL_WarpMouseInWindow(window, (float) x, (float) y);
		if (!SDLVideo.SDL_GetWindowMouseGrab(window)) {
			SDLVideo.SDL_SetWindowMouseGrab(window, true);
		}
	}

	/** Ends 1.8.9's grab, if one is in place, and restores what the window had before it. */
	public static void ungrab(final long window) {
		if (!warping) {
			return;
		}
		SDLVideo.SDL_SetWindowMouseGrab(window, keptBefore);
		if (visibleBefore) {
			SDLMouse.SDL_ShowCursor();
		}
		warping = false;
	}

	/** Sets the system scale hint to {@link Features#RAW_INPUT}'s version, when that changed. SDL reads it at any time. */
	public static void applySystemScale() {
		boolean scale = VersionRules.clientIs(Features.RAW_INPUT, GameVersion.V1_8_9);
		if (systemScale == null ? scale : systemScale != scale) {
			SDLHints.SDL_SetHint(SDLHints.SDL_HINT_MOUSE_RELATIVE_SYSTEM_SCALE, scale ? "1" : "0");
			systemScale = scale;
		}
	}
}
