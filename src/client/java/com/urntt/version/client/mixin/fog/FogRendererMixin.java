package com.urntt.version.client.mixin.fog;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.client.fog.OlderFog;
import com.urntt.version.feature.Features;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3fc;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Which fog there is, and its color: {@link OlderFog}, and {@link Features#DARK_FOG}. */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {
	@Unique
	private static final float BLOCKS_PER_CHUNK = 16.0F;

	@ModifyReturnValue(method = "setupFog", at = @At("RETURN"))
	private FogData version$change(final FogData fog, final Camera camera, final int renderDistanceInChunks, final DeltaTracker deltaTracker,
			final float darkenWorldAmount, final ClientLevel level, final boolean shouldCreateBossFog) {
		OlderFog.change(fog, camera, level, renderDistanceInChunks * BLOCKS_PER_CHUNK, deltaTracker);
		return fog;
	}

	@ModifyExpressionValue(method = "computeFogColor", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/fog/environment/FogEnvironment;getBaseColor(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/Camera;IF)Lorg/joml/Vector3fc;"))
	private Vector3fc version$color(final Vector3fc color, @Local(argsOnly = true) final Camera camera, @Local(argsOnly = true, ordinal = 0) final float partialTicks) {
		return OlderFog.color(color, camera, partialTicks);
	}

	/** The bottom of the world and blindness darkened 1.8.9's lava, too. The game leaves out the one that this names. */
	@ModifyExpressionValue(method = "computeFogColor", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/world/level/material/FogType;LAVA:Lnet/minecraft/world/level/material/FogType;"))
	private FogType version$darkenLava(final FogType lava) {
		return OlderFog.isInOlderLava(lava) ? null : lava;
	}

	/** Night Vision brightened 1.8.9's water instead of getting used to it. The game looks for it in all other fog. */
	@ModifyExpressionValue(method = "computeFogColor", at = @At(value = "FIELD", opcode = Opcodes.GETSTATIC,
			target = "Lnet/minecraft/world/level/material/FogType;WATER:Lnet/minecraft/world/level/material/FogType;"))
	private FogType version$brightenWater(final FogType water) {
		return OlderFog.isInOlderWater(water) ? null : water;
	}
}
