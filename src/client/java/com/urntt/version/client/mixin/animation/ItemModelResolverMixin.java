package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.client.animation.LegacyHeldItems;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#FIRST_PERSON_ITEMS} and {@link Features#THIRD_PERSON_ITEMS}: once an item's layers are resolved for
 * a hand, their display transforms become the old version's. Both the first-person hands and the held item layers of entities
 * resolve their items here. The latter also show 1.7.10's stick in place of a cast fishing rod.
 */
@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
	@Inject(method = "updateForTopItem", at = @At("TAIL"))
	private void version$legacyHeldItems(final ItemStackRenderState output, final ItemStack item,
			final ItemDisplayContext displayContext, final @Nullable Level level, final @Nullable ItemOwner owner,
			final int seed, final CallbackInfo info) {
		LegacyHeldItems.apply(output, item, displayContext);
	}

	@ModifyVariable(method = "updateForLiving", at = @At("HEAD"), argsOnly = true)
	private ItemStack version$shownInThirdPerson(final ItemStack item, @Local(argsOnly = true) final ItemDisplayContext context,
			@Local(argsOnly = true) final LivingEntity holder) {
		return context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND
				? LegacyHeldItems.shownInThirdPerson(item, holder) : item;
	}
}
