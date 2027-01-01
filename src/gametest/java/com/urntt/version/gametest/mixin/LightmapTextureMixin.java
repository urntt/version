package com.urntt.version.gametest.mixin;

import com.mojang.renderpearl.api.textures.GpuTexture;
import net.minecraft.client.renderer.Lightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Test only: lets tests read the colors that light has. */
@Mixin(Lightmap.class)
public abstract class LightmapTextureMixin {
	@ModifyArg(method = "<init>", at = @At(value = "INVOKE",
			target = "Lcom/mojang/renderpearl/api/device/GpuDevice;createTexture(Ljava/lang/String;ILcom/mojang/renderpearl/api/GpuFormat;IIII)Lcom/mojang/renderpearl/api/textures/GpuTexture;"), index = 1)
	private int versionTest$allowReading(final int usage) {
		return usage | GpuTexture.USAGE_COPY_SRC;
	}
}
