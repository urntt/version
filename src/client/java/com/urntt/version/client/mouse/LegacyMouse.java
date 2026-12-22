package com.urntt.version.client.mouse;

import com.mojang.blaze3d.platform.Window;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.jspecify.annotations.Nullable;
import org.lwjgl.sdl.SDLHints;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLVideo;
import org.lwjgl.system.MemoryStack;

/**
 * The two mouse features. Vanilla reads the mouse in SDL3's relative mode while it is grabbed, which reports the
 * mouse's own movement without the system's pointer speed and acceleration.
 *
 * <ul>
 *   <li>{@link Features#MOUSE_INPUT}: 1.8.9 used LWJGL 2, which on Windows ({@code WindowsMouse}) read the cursor's
 *       position, kept the cursor in the window, and moved it back to the window's center after each poll, once per
 *       frame. Its grab here does the same with SDL: no relative mode, a hidden cursor kept in the window, the movement
 *       taken from the cursor's position once per frame, and the cursor moved back to the center after each movement.
 *       The system's pointer settings apply, as they apply to the cursor.</li>
 *   <li>{@link Features#RAW_INPUT}: with relative mode, SDL's {@code SDL_MOUSE_RELATIVE_SYSTEM_SCALE} hint applies the
 *       system's pointer speed and acceleration to the movement too, as 1.8.9 had no raw input. SDL only has a system
 *       scale on Windows and macOS. The hint is only set once the feature was on 1.8.9.</li>
 * </ul>
 *
 * <p>1.8.9's grab asks for the cursor's position instead of following SDL's move events, because on Windows SDL drops
 * the move events that carry the same system time as moving the cursor, or an earlier one. That clock advances only
 * about every 16 ms, so with the cursor moved back every frame most of the movement would be lost.
 *
 * <p>Everything here runs on the render thread, like vanilla's mouse handling.
 */
public final class LegacyMouse {
	private static final Point NO_MOVEMENT = new Point(0.0, 0.0);

	/** Whether the grab in place is 1.8.9's. */
	private static boolean grabbed;
	/** Whether the window kept the mouse and showed the cursor before 1.8.9's grab, to restore them. */
	private static boolean keptBefore;
	private static boolean visibleBefore;
	/**
	 * Where the cursor came to rest when it was last moved back during 1.8.9's grab, in screen coordinates. It is read
	 * back instead of assumed, because the system may place the cursor elsewhere, which must not count as movement.
	 * {@code null} while the window is not focused and the cursor is the user's.
	 */
	private static @Nullable Point rest;
	/** The system scale hint this class set last, or {@code null} if it never set it. */
	private static @Nullable Boolean systemScale;

	private LegacyMouse() {
	}

	/** Whether a grab now should be 1.8.9's. Wayland does not let a program ask for the cursor's position. */
	public static boolean wantsGrab(final Window window) {
		return VersionRules.clientIs(Features.MOUSE_INPUT, GameVersion.V1_8_9) && !window.isWayland();
	}

	/** Whether the grab in place is 1.8.9's. */
	public static boolean isGrabbed() {
		return grabbed;
	}

	/** Grabs the mouse the way LWJGL 2 did, with the cursor in the middle of the window. */
	public static void grab(final Window window) {
		if (!grabbed) {
			keptBefore = SDLVideo.SDL_GetWindowMouseGrab(window.handle());
			visibleBefore = SDLMouse.SDL_CursorVisible();
		}
		SDLMouse.SDL_SetWindowRelativeMouseMode(window.handle(), false);
		SDLMouse.SDL_HideCursor();
		center(window);
		grabbed = true;
	}

	/**
	 * How far the cursor moved since the last call during 1.8.9's grab, in pixels. After a movement the cursor goes back
	 * to the center. While the window is not focused, the cursor is left alone and nothing counts as movement.
	 */
	public static Point takeMovement(final Window window) {
		if (!window.isFocused()) {
			rest = null;
			return NO_MOVEMENT;
		}
		if (rest == null) {
			center(window);
			return NO_MOVEMENT;
		}
		Point from = rest;
		Point to = cursor();
		if (to.equals(from)) {
			return NO_MOVEMENT;
		}
		center(window);
		return new Point(to.x() - from.x(), to.y() - from.y());
	}

	/** Ends 1.8.9's grab, if one is in place, and restores what the window had before it. */
	public static void ungrab(final Window window) {
		if (!grabbed) {
			return;
		}
		SDLVideo.SDL_SetWindowMouseGrab(window.handle(), keptBefore);
		if (visibleBefore) {
			SDLMouse.SDL_ShowCursor();
		}
		grabbed = false;
		rest = null;
	}

	/** Sets the system scale hint to {@link Features#RAW_INPUT}'s version, when that changed. SDL reads it at any time. */
	public static void applySystemScale() {
		boolean scale = VersionRules.clientIs(Features.RAW_INPUT, GameVersion.V1_8_9);
		if (systemScale == null ? scale : systemScale != scale) {
			SDLHints.SDL_SetHint(SDLHints.SDL_HINT_MOUSE_RELATIVE_SYSTEM_SCALE, scale ? "1" : "0");
			systemScale = scale;
		}
	}

	/** Moves the cursor to the middle of the window, remembers where it came to rest, and keeps it in the window. */
	private static void center(final Window window) {
		// Vanilla lets go of the cursor when the window leaves fullscreen.
		if (!SDLVideo.SDL_GetWindowMouseGrab(window.handle())) {
			SDLVideo.SDL_SetWindowMouseGrab(window.handle(), true);
		}
		try (MemoryStack stack = MemoryStack.stackPush()) {
			IntBuffer x = stack.mallocInt(1);
			IntBuffer y = stack.mallocInt(1);
			if (SDLVideo.SDL_GetWindowPosition(window.handle(), x, y)) {
				SDLMouse.SDL_WarpMouseGlobal(x.get(0) + window.getScreenWidth() / 2, y.get(0) + window.getScreenHeight() / 2);
			}
		}
		rest = cursor();
	}

	/** The cursor's position, in screen coordinates. */
	private static Point cursor() {
		try (MemoryStack stack = MemoryStack.stackPush()) {
			FloatBuffer x = stack.mallocFloat(1);
			FloatBuffer y = stack.mallocFloat(1);
			SDLMouse.SDL_GetGlobalMouseState(x, y);
			return new Point(x.get(0), y.get(0));
		}
	}

	/** A position or a movement, in pixels. */
	public record Point(double x, double y) {
	}
}
