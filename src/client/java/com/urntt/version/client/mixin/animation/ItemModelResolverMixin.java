package com.urntt.version.client.mixin.animation;

import com.urntt.version.client.animation.LegacyHeldItems;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#FIRST_PERSON_ITEMS} and {@link Features#THIRD_PERSON_ITEMS}: once an item's layers are resolved for
 * a hand, their display transforms become 1.8.9's. Both the first-person hands and the held item layers of entities
 * resolve their items here.
 */
@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
	@Inject(method = "updateForTopItem", at = @At("TAIL"))
	private void version$legacyHeldItems(final ItemStackRenderState output, final ItemStack item,
			final ItemDisplayContext displayContext, final @Nullable Level level, final @Nullable ItemOwner owner,
			final int seed, final CallbackInfo info) {
		LegacyHeldItems.apply(output, item, displayContext);
	}
}
