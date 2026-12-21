package com.urntt.version.client.mixin.blockentity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.blockentity.state.BeaconRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#BEACON_BEAM}: 1.8.9's beacon beam ({@code BeaconBlockEntityRenderer}) had a glow from 0.2 to 0.8 of
 * the block, turned its inner beam by 0.0375 radians a tick without wrapping around, kept its width at any distance,
 * and ended at the top of the world ({@code BeaconBlockEntity}). Vanilla's glow goes from 0.25 to 0.75, its beam turns
 * by 2.25 degrees a tick, both widen beyond 96 blocks, and the last section reaches 2048 blocks up
 * ({@code BeaconRenderer}). The end gateway shares the beam's code; it did not exist in 1.8.9 and keeps vanilla's.
 */
@Mixin(BeaconRenderer.class)
public abstract class BeaconRendererMixin {
	/** The height vanilla gives the last section, which reaches into the sky. */
	@Unique
	private static final int SKY_HEIGHT = 2048;
	@Unique
	private static final float GLOW_RADIUS_1_8_9 = 0.3F;
	/** 1.8.9's turn of the inner beam per tick, in radians. */
	@Unique
	private static final double TURN_PER_TICK_1_8_9 = 0.025 * 1.5;
	/** The beam is square, so its turn only matters modulo a quarter turn. */
	@Unique
	private static final double QUARTER_TURN = Math.PI / 2.0;
	/** Whether the beam being drawn is a beacon's with 1.8.9's look. Beams are drawn on the render thread only. */
	@Unique
	private static boolean version$legacy;

	@WrapOperation(method = "submit", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;FFIII)V"))
	private void version$legacyBeacon(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final float beamRadiusScale, final float animationTime, final int beamStart, final int height, final int color,
			final Operation<Void> original, @Local(argsOnly = true) final BeaconRenderState state) {
		if (!VersionRules.clientIs(Features.BEACON_BEAM, GameVersion.V1_8_9)) {
			original.call(poseStack, submitNodeCollector, beamRadiusScale, animationTime, beamStart, height, color);
			return;
		}
		int legacyHeight = height == SKY_HEIGHT
				? Minecraft.getInstance().level.getMaxY() + 1 - (state.blockPos.getY() + beamStart)
				: height;
		version$legacy = true;
		try {
			original.call(poseStack, submitNodeCollector, 1.0F, animationTime, beamStart, legacyHeight, color);
		} finally {
			version$legacy = false;
		}
	}

	@WrapOperation(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;FFIII)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/renderer/blockentity/BeaconRenderer;submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V"))
	private static void version$legacyGlow(final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector,
			final Identifier beamLocation, final float scale, final float animationTime, final int beamStart, final int height,
			final int color, final float solidBeamRadius, final float beamGlowRadius, final Operation<Void> original) {
		original.call(poseStack, submitNodeCollector, beamLocation, scale, animationTime, beamStart, height, color,
				solidBeamRadius, version$legacy ? GLOW_RADIUS_1_8_9 : beamGlowRadius);
	}

	@WrapOperation(method = "submitBeaconBeam(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/resources/Identifier;FFIIIFF)V",
			at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;rotateDegrees(Lcom/mojang/math/Axis;F)V"))
	private static void version$legacyTurn(final PoseStack poseStack, final Axis axis, final float angle,
			final Operation<Void> original, @Local(argsOnly = true, ordinal = 1) final float animationTime) {
		if (!version$legacy) {
			original.call(poseStack, axis, angle);
			return;
		}
		// Vanilla's angle has the time within 40 ticks; 1.8.9 used the whole time, whose fraction is the same.
		double time = Minecraft.getInstance().level.getGameTime() + Mth.frac(animationTime);
		float legacyAngle = (float) Math.toDegrees((time * TURN_PER_TICK_1_8_9) % QUARTER_TURN) - 45.0F;
		original.call(poseStack, axis, legacyAngle);
	}
}
