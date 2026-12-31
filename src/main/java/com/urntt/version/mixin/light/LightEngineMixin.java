package com.urntt.version.mixin.light;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.feature.Features;
import com.urntt.version.light.WaterLight;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#WATER_LIGHT}, where the light engine asks how much light a block takes away. */
@Mixin(LightEngine.class)
public abstract class LightEngineMixin {
	@Shadow
	@Final
	protected LightChunkGetter chunkSource;

	/** The same for all blocks of one run, which asks for each of them. */
	@Unique
	private boolean version$isOlder;

	@Inject(method = "runLightUpdates", at = @At("HEAD"))
	private void version$chooseVersion(final CallbackInfoReturnable<Integer> cir) {
		this.version$isOlder = WaterLight.isOlder(this.chunkSource.getLevel());
	}

	@ModifyReturnValue(method = "getOpacity", at = @At("RETURN"))
	private int version$lightThroughWater(final int opacity, final BlockState state) {
		return this.version$isOlder ? WaterLight.older(state, opacity) : opacity;
	}
}
