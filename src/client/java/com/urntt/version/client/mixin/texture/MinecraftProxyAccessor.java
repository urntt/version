package com.urntt.version.client.mixin.texture;

import java.net.Proxy;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The proxy the launcher started the game with, for downloads. */
@Mixin(Minecraft.class)
public interface MinecraftProxyAccessor {
	@Accessor("proxy")
	Proxy version$proxy();
}
