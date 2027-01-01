package com.urntt.version.client.mixin.texture;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.client.VersionClient;
import com.urntt.version.feature.Features;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BLOCK_ITEM_TEXTURES}: 1.8.9's water is blue itself, and only swamps change it. */
@Mixin(Biome.class)
public abstract class WaterColorMixin {
	@ModifyReturnValue(method = "getWaterColor", at = @At("RETURN"))
	private int version$legacyWaterColor(final int color) {
		return VersionClient.textures().waterColor(color);
	}
}
