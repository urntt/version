package com.urntt.version.gametest.mixin;

import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: puts the mouse handler in the grabbed state and reads what it added up from a move. */
@Mixin(MouseHandler.class)
public interface MouseHandlerAccessor {
	@Accessor("mouseGrabbed")
	void versionTest$setMouseGrabbed(boolean grabbed);

	@Accessor("ignoreFirstMove")
	void versionTest$setIgnoreFirstMove(boolean ignore);

	@Accessor("xpos")
	double versionTest$getXpos();

	@Accessor("xpos")
	void versionTest$setXpos(double xpos);

	@Accessor("ypos")
	void versionTest$setYpos(double ypos);

	@Accessor("accumulatedDX")
	double versionTest$getAccumulatedDX();
}
