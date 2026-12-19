package com.urntt.version.gametest.mixin;

import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the window's focus, which the mouse handler requires before it reads any movement. */
@Mixin(Window.class)
public interface WindowAccessor {
	@Accessor("focused")
	boolean versionTest$isFocused();

	@Accessor("focused")
	void versionTest$setFocused(boolean focused);
}
