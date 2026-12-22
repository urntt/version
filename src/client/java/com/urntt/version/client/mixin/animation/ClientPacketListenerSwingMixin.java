package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.LegacySwings;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#USE_SWING}, for uses the server decides about, such as feeding an animal: it sends the player the swing
 * then ({@code ServerGamePacketListenerImpl.handleInteract}), which 1.8.9's server never did.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerSwingMixin {
	@WrapOperation(method = "handleSwingAnimation", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
	private boolean version$useWithoutSwing(final LivingEntity entity, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original) {
		if (entity instanceof LocalPlayer player && LegacySwings.hidesServerSwing(player)
				&& VersionRules.clientIs(Features.USE_SWING, GameVersion.V1_8_9)) {
			return LegacySwings.withoutDrawing(() -> original.call(entity, hand, animation, sendToSwingingEntity));
		}
		return original.call(entity, hand, animation, sendToSwingingEntity);
	}
}
