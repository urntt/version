package com.urntt.version.recipe;

import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * {@link Features#NOTCH_APPLE}: until 1.9, eight blocks of gold and an apple made an enchanted golden apple. The recipe is always
 * there, but only makes something while the server follows 1.8.9.
 */
public final class OlderRecipes {
	private static final ResourceKey<Recipe<?>> ENCHANTED_GOLDEN_APPLE =
			ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "enchanted_golden_apple"));

	private OlderRecipes() {
	}

	/** Whether {@code recipe} makes something right now. */
	public static boolean works(final RecipeHolder<?> recipe) {
		return isAllowed() || !recipe.id().equals(ENCHANTED_GOLDEN_APPLE);
	}

	/** Whether all recipes of this mod make something right now. */
	public static boolean isAllowed() {
		return VersionRules.server(Features.NOTCH_APPLE) == GameVersion.V1_8_9;
	}
}
