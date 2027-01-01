package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacySwaps;
import com.urntt.version.feature.Features;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#ARMOR_SWAP}: using armor does nothing while the player wears some. */
@Mixin(MultiPlayerGameMode.class)
public abstract class ArmorUseMixin {
	@Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
	private void version$keepArmor(final Player player, final InteractionHand hand, final CallbackInfoReturnable<InteractionResult> cir) {
		if (LegacySwaps.isKept(player, player.getItemInHand(hand))) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
