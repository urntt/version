package com.urntt.version.client.mixin.sky;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#CLOUD_HEIGHT}: how high 1.8.9's clouds were, with the third of a block that it drew them above that. */
@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {
	@Unique
	private static final float OLDER_CLOUDS = 128.33F;

	@WrapOperation(method = "extract", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
			target = "Lnet/minecraft/client/renderer/state/level/LevelRenderState;cloudHeight:F"))
	private void version$lowerClouds(final LevelRenderState state, final float height, final Operation<Void> original) {
		original.call(state, VersionRules.client(Features.CLOUD_HEIGHT) == GameVersion.CURRENT ? height : OLDER_CLOUDS);
	}
}
