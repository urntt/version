package com.urntt.version.mixin.light;

import com.urntt.version.feature.Features;
import com.urntt.version.light.WaterLight;
import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ThreadedLevelLightEngine;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#WATER_LIGHT}: chunks that get their first light note which version it is of. */
@Mixin(ThreadedLevelLightEngine.class)
public abstract class ThreadedLevelLightEngineMixin extends LevelLightEngine {
	private ThreadedLevelLightEngineMixin(final LightChunkGetter chunks, final boolean hasBlockLight, final boolean hasSkyLight) {
		super(chunks, hasBlockLight, hasSkyLight);
	}

	@Inject(method = "lightChunk", at = @At("HEAD"))
	private void version$noteVersion(final ChunkAccess chunk, final boolean isLit, final CallbackInfoReturnable<CompletableFuture<ChunkAccess>> cir) {
		if (!isLit) {
			WaterLight.setOlderLight(chunk, this.levelHeightAccessor instanceof BlockGetter level && WaterLight.isOlder(level));
		}
	}
}
