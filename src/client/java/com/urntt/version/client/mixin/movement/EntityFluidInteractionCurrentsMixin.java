package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Currents for the local player only.
 *
 * <ul>
 *   <li>{@link Features#WATER_CURRENT}: while adding up the flows of the water blocks, vanilla scales the flow down by
 *       the water's height above the feet where that is below 0.4 ({@code update}). 1.8.9 added up the flows as they
 *       were, each of length 1 or 0, before normalizing the sum; {@code CurrentAccumulatorMixin} does the
 *       normalizing.</li>
 *   <li>{@link Features#LAVA_CURRENT}: vanilla pushes entities along flowing lava by 0.0023 blocks per tick (0.007 where
 *       lava is fast), and by at least 0.0045 at rest ({@code applyCurrentsTo}). 1.8.9 only pushed along water
 *       ({@code Entity.checkWaterState}). Lava's push is taken as zero.</li>
 * </ul>
 */
@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionCurrentsMixin {
	/** The height below which vanilla scales a flow down ({@code current.height < 0.4}). */
	@ModifyExpressionValue(method = "update", at = @At(value = "CONSTANT", args = "doubleValue=0.4"))
	private double version$unscaledWaterFlow(final double scaledBelow, @Local final FluidState state,
			@Local(argsOnly = true) final Entity entity) {
		if (state.getType() == Fluids.WATER && entity instanceof LocalPlayer
				&& VersionRules.clientIs(Features.WATER_CURRENT, GameVersion.V1_8_9)) {
			return Double.NEGATIVE_INFINITY;
		}
		return scaledBelow;
	}

	@WrapOperation(method = "applyCurrentsTo",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/material/Fluid;getFlowScale(Lnet/minecraft/world/level/Level;)D"))
	private double version$lavaCurrent(final Fluid fluid, final Level level, final Operation<Double> original,
			@Local(argsOnly = true) final Entity entity) {
		if (fluid == Fluids.LAVA && entity instanceof LocalPlayer
				&& VersionRules.clientIs(Features.LAVA_CURRENT, GameVersion.V1_8_9)) {
			return 0.0;
		}
		return original.call(fluid, level);
	}
}
