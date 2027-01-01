package com.urntt.version.client.mixin.fog;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.client.fog.FogShader;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Teaches the game's shaders 1.8.9's kinds of fog, see {@link FogShader}. */
@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
	@ModifyArg(method = "loadInclude", index = 1, at = @At(value = "INVOKE",
			target = "Lcom/mojang/blaze3d/pipeline/ShaderSource$CachedIncludeSource;create(Lnet/minecraft/resources/Identifier;Ljava/lang/String;)Lcom/mojang/blaze3d/pipeline/ShaderSource$CachedIncludeSource;"))
	private static String version$addFog(final Identifier id, final String source) {
		return FogShader.addToInclude(id, source);
	}

	@ModifyExpressionValue(method = "loadShader", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/packs/resources/Resource;readAllAsString()Ljava/lang/String;"))
	private static String version$addCloudColor(final String source, @Local(argsOnly = true) final Identifier location) {
		return FogShader.addToShader(location, source);
	}
}
