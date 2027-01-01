package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.block.LegacyPlacing;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What players place where, for all features that {@link LegacyPlacing} knows. Both sides ask, each for itself. */
@Mixin(BlockItem.class)
public abstract class PlacementMixin {
	@ModifyExpressionValue(method = "place", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/BlockItem;getPlacementState("
			+ "Lnet/minecraft/world/item/context/BlockPlaceContext;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private @Nullable BlockState version$adjust(final @Nullable BlockState state, @Local(ordinal = 1) final BlockPlaceContext context) {
		return state == null ? null : LegacyPlacing.adjust(context, state);
	}

	@Inject(method = "placeBlock", at = @At("HEAD"))
	private void version$turnOtherHalf(final BlockPlaceContext context, final BlockState state, final CallbackInfoReturnable<Boolean> cir) {
		LegacyPlacing.turnOtherHalf(context, state);
	}
}
