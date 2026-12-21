package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacyInventoryEffects;
import com.urntt.version.feature.Features;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#INVENTORY_EFFECTS}: an inventory with effects takes 1.8.9's place, right of the middle, as soon as it
 * places itself and before it makes its slots; and, as in 1.8.9, it takes the place again when an effect begins or
 * ends while it is open.
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {
	@Shadow
	protected int leftPos;
	@Shadow
	@Final
	protected int imageWidth;
	/** Whether the screen was placed beside 1.8.9's list of effects when it was last laid out. */
	@Unique
	private boolean version$besideEffects;

	protected AbstractContainerScreenMixin(final Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;updateSlotWidgets()V"))
	private void version$placeBesideEffects(final CallbackInfo info) {
		this.version$besideEffects = LegacyInventoryEffects.applies(this);
		if (this.version$besideEffects) {
			this.leftPos = LegacyInventoryEffects.leftPos(this.width, this.imageWidth);
		}
	}

	@Inject(method = "containerTick", at = @At("TAIL"))
	private void version$followEffects(final CallbackInfo info) {
		if (LegacyInventoryEffects.applies(this) != this.version$besideEffects) {
			this.rebuildWidgets();
		}
	}
}
