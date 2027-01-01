package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ATTACHING}: redstone wire, which also lies on glowstone. */
@Mixin(RedstoneWireBlock.class)
public abstract class AttachedWireMixin {
	@Inject(method = "canSurviveOn", at = @At("HEAD"), cancellable = true)
	private void version$hold(final BlockGetter level, final BlockPos support, final BlockState state,
			final CallbackInfoReturnable<Boolean> cir) {
		if (LegacySupports.isOlder(level, Features.ATTACHING)) {
			cir.setReturnValue(state.is(Blocks.GLOWSTONE) || LegacySupports.holdsOnTop(level, support));
		}
	}

	/** In 1.8.9, wire only climbs full blocks, not slabs and stairs that hold other wire. */
	@ModifyExpressionValue(method = "getConnectingSide(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/core/Direction;Z)Lnet/minecraft/world/level/block/state/properties/RedstoneSide;",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/RedstoneWireBlock;canSurviveOn("
					+ "Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean version$climb(final boolean holds, @Local(argsOnly = true) final BlockGetter level, @Local(argsOnly = true) final BlockPos pos,
			@Local(argsOnly = true) final Direction direction) {
		return LegacySupports.isOlder(level, Features.ATTACHING) ? LegacySupports.holdsSides(level, pos.relative(direction)) : holds;
	}
}
