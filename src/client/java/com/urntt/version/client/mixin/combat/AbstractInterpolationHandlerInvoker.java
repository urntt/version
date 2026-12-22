package com.urntt.version.client.mixin.combat;

import net.minecraft.world.entity.AbstractInterpolationHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets a mob that moved by itself go on following the server's position. */
@Mixin(AbstractInterpolationHandler.class)
public interface AbstractInterpolationHandlerInvoker {
	@Invoker("setLastPositionAndRotation")
	void version$setLastPositionAndRotation();
}
