package com.urntt.version.gametest.mixin;

import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test only: places the camera at the entity for a given partial tick, to read where it ends up. */
@Mixin(Camera.class)
public interface CameraInvoker {
	@Invoker("alignWithEntity")
	void versionTest$alignWithEntity(float partialTicks);
}
