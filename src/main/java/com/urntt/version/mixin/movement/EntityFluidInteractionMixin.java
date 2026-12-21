package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.feature.Features;
import com.urntt.version.movement.LegacyFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * {@link Features#FLUID_BOX} for players, on both sides: while {@code update} goes through the fluid blocks of a
 * player's box, {@link LegacyFluids} decides which water and lava blocks count, by 1.8.9's rule, and completes the
 * result afterwards. The server decides falling into water and burning in lava with it. Every other entity stays
 * vanilla.
 */
@Mixin(EntityFluidInteraction.class)
public abstract class EntityFluidInteractionMixin {
	@WrapMethod(method = "update")
	private boolean version$legacyFluidBox(final Entity entity, final boolean ignoreCurrent, final Operation<Boolean> original) {
		if (!(entity instanceof Player player) || !LegacyFluids.appliesTo(player)) {
			return original.call(entity, ignoreCurrent);
		}
		boolean inAnyFluid = LegacyFluids.update(player, () -> original.call(entity, ignoreCurrent));
		LegacyFluids.afterUpdate(player, (EntityFluidInteraction) (Object) this);
		return inAnyFluid;
	}

	/** The box's bottom in {@code !(fluidTop < box.minY)}, the first read of it after a fluid block's height. */
	@ModifyExpressionValue(method = "update", at = @At(value = "FIELD", target = "Lnet/minecraft/world/phys/AABB;minY:D"),
			slice = @Slice(from = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/level/material/FluidState;getHeight(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)F")))
	private double version$legacyFluidBlock(final double bottom, @Local final FluidState state,
			@Local final BlockPos.MutableBlockPos pos) {
		return LegacyFluids.comparedBottom(bottom, state, pos);
	}
}
