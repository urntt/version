package com.urntt.version.mixin.recipe;

import com.urntt.version.recipe.OlderRecipes;
import java.lang.ref.WeakReference;
import java.util.Optional;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeCache;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link OlderRecipes}: crafters remember what they have found, which is over once the version changes. */
@Mixin(RecipeCache.class)
public abstract class RecipeCacheMixin {
	/** The game forgets everything when this is another one. */
	@Shadow
	private WeakReference<@Nullable RecipeManager> cachedRecipeManager;

	@Unique
	private boolean version$wasAllowed;

	@Inject(method = "get", at = @At("HEAD"))
	private void version$forget(final ServerLevel level, final CraftingInput input,
			final CallbackInfoReturnable<Optional<RecipeHolder<CraftingRecipe>>> cir) {
		if (this.version$wasAllowed != OlderRecipes.isAllowed()) {
			this.version$wasAllowed = OlderRecipes.isAllowed();
			this.cachedRecipeManager = new WeakReference<>(null);
		}
	}
}
