package com.urntt.version.mixin.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#SIGN_EDIT}: vanilla opens a sign that neither runs commands nor is waxed for editing. In 1.8.9
 * ({@code SignBlock.onUse}), a click did nothing else than to run commands.
 */
@Mixin(SignBlock.class)
public abstract class SignBlockMixin {
	/** Only the server gets here, after the commands and the wax. */
	@Inject(method = "useWithoutItem", cancellable = true, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/SignBlock;otherPlayerIsEditingSign("
					+ "Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/block/entity/SignBlockEntity;)Z"))
	private void version$keepText(final BlockState state, final Level level, final BlockPos pos, final Player player, final BlockHitResult hit,
			final CallbackInfoReturnable<InteractionResult> cir) {
		if (VersionRules.server(Features.SIGN_EDIT) == GameVersion.V1_8_9) {
			cir.setReturnValue(InteractionResult.SUCCESS_SERVER);
		}
	}
}
