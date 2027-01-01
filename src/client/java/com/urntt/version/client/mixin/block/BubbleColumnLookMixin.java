package com.urntt.version.client.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BUBBLE_COLUMNS}: with 1.8.9's behavior, they have neither bubbles nor sounds. */
@Mixin(BubbleColumnBlock.class)
public abstract class BubbleColumnLookMixin {
	@Inject(method = "animateTick", at = @At("HEAD"), cancellable = true)
	private void version$hideBubbles(final BlockState state, final Level level, final BlockPos pos, final RandomSource random, final CallbackInfo ci) {
		if (VersionRules.clientIs(Features.BUBBLE_COLUMNS, GameVersion.V1_8_9)) {
			ci.cancel();
		}
	}
}
