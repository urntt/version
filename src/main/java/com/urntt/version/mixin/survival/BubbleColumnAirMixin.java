package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BUBBLE_COLUMNS}: who is under water drowns there as in all other water in 1.8.9. */
@Mixin(LivingEntity.class)
public abstract class BubbleColumnAirMixin {
	@WrapOperation(method = "baseTick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
	private boolean version$breatheInColumn(final BlockState state, final Object column, final Operation<Boolean> original) {
		return original.call(state, column) && !VersionRules.is(Features.BUBBLE_COLUMNS, GameVersion.V1_8_9, (LivingEntity) (Object) this);
	}
}
