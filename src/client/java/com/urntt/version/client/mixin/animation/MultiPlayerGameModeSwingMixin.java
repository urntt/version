package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.LegacySwings;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#DROP_SWING}, for the drop key: vanilla swings the arm ({@code MultiPlayerGameMode.dropItem}), 1.8.9 did
 * not ({@code ClientPlayerEntity.dropSelectedItem}).
 */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeSwingMixin {
	@WrapOperation(method = "dropItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
	private boolean version$dropWithoutSwing(final LocalPlayer player, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original) {
		if (VersionRules.clientIs(Features.DROP_SWING, GameVersion.V1_8_9)) {
			return LegacySwings.withoutDrawing(() -> original.call(player, hand, animation, sendToSwingingEntity));
		}
		return original.call(player, hand, animation, sendToSwingingEntity);
	}
}
