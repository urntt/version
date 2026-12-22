package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.animation.LegacySwings;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#DROP_SWING}, for items dropped out of a screen: vanilla swings the arm for them
 * ({@code LivingEntity.drop}), 1.8.9 did not. Also leaves out the swings {@link LegacySwings#withoutDrawing} hides.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntitySwingMixin {
	@WrapOperation(method = "drop", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z"))
	private boolean version$dropWithoutSwing(final LivingEntity entity, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original) {
		if (entity instanceof LocalPlayer && VersionRules.clientIs(Features.DROP_SWING, GameVersion.V1_8_9)) {
			return LegacySwings.withoutDrawing(() -> original.call(entity, hand, animation, sendToSwingingEntity));
		}
		return original.call(entity, hand, animation, sendToSwingingEntity);
	}

	@WrapOperation(method = "swing", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity$SwingState;startIfAble(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;I)Z"))
	private boolean version$hideSwing(final LivingEntity.SwingState state, final InteractionHand hand,
			final SwingAnimation animation, final int durationTicks, final Operation<Boolean> original) {
		// Entities of the integrated server swing on another thread.
		if ((Object) this instanceof LocalPlayer && LegacySwings.isHidden()) {
			return false;
		}
		return original.call(state, hand, animation, durationTicks);
	}
}
