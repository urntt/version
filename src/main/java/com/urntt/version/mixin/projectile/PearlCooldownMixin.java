package com.urntt.version.mixin.projectile;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.UseCooldown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#PEARL_COOLDOWN}: vanilla lets a player throw the next ender pearl after a second. In 1.8.9, items had no
 * cooldown.
 */
@Mixin(UseCooldown.class)
public abstract class PearlCooldownMixin {
	/** Clients without the mod start the cooldown themselves when they throw, so the server tells them to end it. */
	@Inject(method = "apply", at = @At("HEAD"), cancellable = true)
	private void version$dontWait(final ItemStack stack, final LivingEntity user, final CallbackInfo ci) {
		if (stack.is(Items.ENDER_PEARL) && user instanceof Player player
				&& VersionRules.is(Features.PEARL_COOLDOWN, GameVersion.V1_8_9, user)) {
			player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(stack));
			ci.cancel();
		}
	}
}
