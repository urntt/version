package com.urntt.version.mixin.recipe;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.recipe.OlderRecipes;
import java.util.Optional;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link OlderRecipes}, where crafting tables and inventories look for one. No other recipe makes something of the same items. */
@Mixin(RecipeManager.class)
public abstract class RecipeManagerMixin {
	@ModifyReturnValue(method = {
			"getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;"
					+ "Lnet/minecraft/world/level/Level;)Ljava/util/Optional;",
			"getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;"
					+ "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;"
	}, at = @At("RETURN"))
	private <T extends RecipeHolder<?>> Optional<T> version$leaveOutOlder(final Optional<T> recipe) {
		return recipe.filter(OlderRecipes::works);
	}
}
