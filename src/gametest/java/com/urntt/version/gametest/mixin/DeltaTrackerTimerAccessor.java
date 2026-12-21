package com.urntt.version.gametest.mixin;

import net.minecraft.client.DeltaTracker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: sets how much of the current tick has passed, so that a frame's turn can be measured exactly. */
@Mixin(DeltaTracker.Timer.class)
public interface DeltaTrackerTimerAccessor {
	@Accessor("deltaTickResidual")
	void versionTest$setDeltaTickResidual(float residual);
}
