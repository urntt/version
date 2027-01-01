package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BUBBLE_COLUMNS}: 1.8.9 had only water where there are bubble columns now. The blocks stay, so that worlds
 * do not change, but they do nothing to what is in them. Water does its part by itself, because columns have water in them.
 */
@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnBlockMixin {
	@Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
	private void version$moveNothing(final BlockState state, final Level level, final BlockPos pos, final Entity entity,
			final InsideBlockEffectApplier effects, final boolean isPrecise, final CallbackInfo ci) {
		if (VersionRules.is(Features.BUBBLE_COLUMNS, GameVersion.V1_8_9, entity)) {
			ci.cancel();
		}
	}
}
