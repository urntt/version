package com.urntt.version.gametest.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: puts the mouse handler in the grabbed state, ready to read the next move. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
	@Accessor("mouseGrabbed")
	void versionTest$setMouseGrabbed(boolean grabbed);

	@Accessor("ignoreFirstMove")
	void versionTest$setIgnoreFirstMove(boolean ignore);
}
