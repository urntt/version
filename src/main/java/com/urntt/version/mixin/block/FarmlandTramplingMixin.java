package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#TRAMPLING}: vanilla only lets those trample farmland whose width squared times height is more than 0.512, and
 * players only where they may build. 1.8.9 ({@code FarmlandBlock.onLandedUpon}) let everyone, and left out the damage of the
 * fall, too, where the rule for mob griefing kept a mob from it.
 */
@Mixin(FarmlandBlock.class)
public abstract class FarmlandTramplingMixin {
	@ModifyExpressionValue(method = "fallOn", at = @At(value = "CONSTANT", args = "floatValue=0.512"))
	private float version$smallest(final float smallest, @Local(argsOnly = true) final Entity entity) {
		return VersionRules.is(Features.TRAMPLING, GameVersion.V1_8_9, entity) ? 0.0F : smallest;
	}

	@ModifyExpressionValue(method = "fallOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/server/MinecraftServer;isUnderSpawnProtection(Lnet/minecraft/server/level/ServerLevel;"
					+ "Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Z"))
	private boolean version$ignoreProtection(final boolean isProtected, @Local(argsOnly = true) final Entity entity) {
		return isProtected && !VersionRules.is(Features.TRAMPLING, GameVersion.V1_8_9, entity);
	}

	@ModifyExpressionValue(method = "fallOn", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"))
	private Object version$noteRule(final Object isAllowed, @Local(argsOnly = true) final Entity entity,
			@Share("landsSoftly") final LocalBooleanRef landsSoftly) {
		landsSoftly.set(!(Boolean) isAllowed && VersionRules.is(Features.TRAMPLING, GameVersion.V1_8_9, entity));
		return isAllowed;
	}

	@WrapOperation(method = "fallOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;fallOn("
			+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;"
			+ "Lnet/minecraft/world/entity/Entity;D)V"))
	private void version$land(final FarmlandBlock block, final Level level, final BlockState state, final BlockPos pos, final Entity entity,
			final double distance, final Operation<Void> original, @Share("landsSoftly") final LocalBooleanRef landsSoftly) {
		if (!landsSoftly.get()) {
			original.call(block, level, state, pos, entity, distance);
		}
	}
}
