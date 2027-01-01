package com.urntt.version.client.mixin.light;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientLevel.class)
public interface ClientLevelInvoker {
	/** For how many ticks lightning still lights the sky, which players can turn off. */
	@Invoker("getSkyFlashTime")
	int version$getSkyFlashTime();
}
