package com.urntt.version.client.mixin.camera;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.urntt.version.client.mouse.LegacyMouse;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Grabs and releases the mouse the way {@link LegacyMouse} decides: in vanilla's relative mode, or the way LWJGL 2 did
 * for {@link com.urntt.version.feature.Features#MOUSE_INPUT}.
 */
@Mixin(InputConstants.class)
public abstract class InputConstantsMixin {
	@WrapMethod(method = "grabMouse")
	private static void version$grabMouse(final Window window, final double xpos, final double ypos, final Operation<Void> original) {
		LegacyMouse.applySystemScale();
		if (LegacyMouse.wantsWarping()) {
			LegacyMouse.grab(window.handle(), xpos, ypos);
			return;
		}
		LegacyMouse.ungrab(window.handle());
		original.call(window, xpos, ypos);
	}

	@WrapMethod(method = "releaseMouse")
	private static void version$releaseMouse(final Window window, final double xpos, final double ypos, final Operation<Void> original) {
		LegacyMouse.ungrab(window.handle());
		original.call(window, xpos, ypos);
	}
}
