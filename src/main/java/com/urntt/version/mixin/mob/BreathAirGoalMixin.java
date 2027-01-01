package com.urntt.version.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.BreathAirGoal;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BUBBLE_COLUMNS}: dolphins do not look for air where there is none with 1.8.9's behavior. */
@Mixin(BreathAirGoal.class)
public abstract class BreathAirGoalMixin {
	@Shadow
	@Final
	private PathfinderMob mob;

	@WrapOperation(method = "givesAir",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;is(Ljava/lang/Object;)Z"))
	private boolean version$findAirInColumn(final BlockState state, final Object column, final Operation<Boolean> original) {
		return original.call(state, column) && !VersionRules.is(Features.BUBBLE_COLUMNS, GameVersion.V1_8_9, this.mob);
	}
}
