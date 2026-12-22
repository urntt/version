package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Objects;
import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#HAND_DIP}: the first-person main hand rises towards the cube of the attack strength, so it dips after
 * every swing. 1.8.9's ({@code HeldItemRenderer.updateHeldItems}) always rose towards full height while the item stayed
 * the same.
 *
 * <p>{@link Features#HELD_COUNT}: the hand goes down and up again when the item in it is no longer the same, which
 * includes its count and components, except the item's damage. 1.7.10 ({@code ItemInHandRenderer.tick}) took over another
 * stack of the same item at once if its metadata, which also held its damage, was the same. The damage only counts here
 * when the player switched slots: 1.7.10's client predicted the wear of an item and so rarely received another damage,
 * while the current one waits for the server's, so the hand would go down at every use.
 */
@Mixin(FirstPersonHandsAndItems.class)
public abstract class FirstPersonHandsAndItemsMixin {
	@Shadow
	private ItemStack mainHandItem;
	/** The slot of the item the main hand shows. */
	@Unique
	private int version$shownSlot = -1;

	@ModifyExpressionValue(method = "tick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getItemSwapScale(F)F"))
	private float version$noDip(final float scale) {
		return VersionRules.clientIs(Features.HAND_DIP, GameVersion.V1_8_9) ? 1.0F : scale;
	}

	@ModifyReturnValue(method = "shouldInstantlyReplaceVisibleItem", at = @At("RETURN"))
	private boolean version$sameKind(final boolean replace, final ItemStack visible, final ItemStack expected,
			final LocalPlayer player) {
		if (visible.isEmpty() || !visible.is(expected.getItem()) || !VersionRules.clientIs(Features.HELD_COUNT, GameVersion.V1_7_10)) {
			return replace;
		}
		boolean switched = expected == player.getMainHandItem() && this.version$shownSlot != player.getInventory().getSelectedSlot();
		return (!switched || visible.getDamageValue() == expected.getDamageValue())
				&& Objects.equals(visible.get(DataComponents.POTION_CONTENTS), expected.get(DataComponents.POTION_CONTENTS));
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void version$rememberSlot(final LocalPlayer player, final CallbackInfo ci) {
		if (this.mainHandItem == player.getMainHandItem()) {
			this.version$shownSlot = player.getInventory().getSelectedSlot();
		}
	}
}
