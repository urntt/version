package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyInventoryEffects;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#RECIPE_BOOK}: the recipe book came in 1.12. With 1.8.9's version the screens that have one (the
 * inventory, the crafting table, and furnaces) get no button for it, and the book stays hidden even when it was left
 * open, without changing that saved setting. {@link Features#INVENTORY_EFFECTS}: where the screen places itself
 * without the book, the inventory takes 1.8.9's place beside its effects.
 */
@Mixin(AbstractRecipeBookScreen.class)
public abstract class AbstractRecipeBookScreenMixin {
	@Shadow
	@Final
	private RecipeBookComponent<?> recipeBookComponent;

	@Inject(method = "init", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/recipebook/RecipeBookComponent;init(IILnet/minecraft/client/Minecraft;)V",
			shift = At.Shift.AFTER))
	private void version$hideRecipeBook(final CallbackInfo info) {
		if (VersionRules.clientIs(Features.RECIPE_BOOK, GameVersion.V1_8_9)) {
			((AbstractWidgetAccessor) this.recipeBookComponent).version$setVisible(false);
		}
	}

	@WrapOperation(method = "init", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractRecipeBookScreen;initButton()V"))
	private void version$withoutRecipeBookButton(final AbstractRecipeBookScreen<?> screen, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.RECIPE_BOOK, GameVersion.V1_8_9)) {
			original.call(screen);
		}
	}

	@Inject(method = "updateScreenPositions", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;updateScreenPositions()V"))
	private void version$besideEffects(final CallbackInfo info) {
		AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) (Object) this;
		if (!this.recipeBookComponent.isVisible() && LegacyInventoryEffects.applies(screen)) {
			ContainerScreenAccessor position = (ContainerScreenAccessor) screen;
			position.version$setLeftPos(LegacyInventoryEffects.leftPos(screen.width, position.version$getImageWidth()));
		}
	}
}
