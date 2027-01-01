package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#ATTACHING}: rails, also those that go up at the side of a block. */
@Mixin(BaseRailBlock.class)
public abstract class AttachedRailMixin {
	@WrapOperation(method = {"canSurvive", "shouldBeRemoved"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/BaseRailBlock;canSupportRigidBlock(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Z"))
	private static boolean version$hold(final BlockGetter level, final BlockPos support, final Operation<Boolean> original) {
		return LegacySupports.isOlder(level, Features.ATTACHING) ? LegacySupports.holdsOnTop(level, support) : original.call(level, support);
	}
}
