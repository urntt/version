package com.urntt.version.client.mixin.fog;

import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.CloudRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@link Features#DISTANCE_FOG}: 1.8.9 drew clouds up to about 384 blocks away, or 256 as flat ones
 * ({@code WorldRenderer.renderFancyClouds} and {@code renderClouds}), where they had the color of its fog. Now they go on and
 * fade out.
 */
@Mixin(CloudRenderer.class)
public abstract class CloudRendererMixin {
	@Unique
	private static final int FANCY_CHUNKS = 24;
	@Unique
	private static final int FLAT_CHUNKS = 16;

	@ModifyVariable(method = "prepare(ILnet/minecraft/client/CloudStatus;FILnet/minecraft/world/phys/Vec3;JF)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int version$range(final int range, @Local(argsOnly = true) final CloudStatus status) {
		if (VersionRules.client(Features.DISTANCE_FOG) == GameVersion.CURRENT) {
			return range;
		}
		return Math.min(range, status == CloudStatus.FANCY ? FANCY_CHUNKS : FLAT_CHUNKS);
	}
}
