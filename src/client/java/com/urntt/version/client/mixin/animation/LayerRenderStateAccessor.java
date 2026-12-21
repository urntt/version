package com.urntt.version.client.mixin.animation;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The display transform a layer of an item is drawn with, for {@code LegacyHeldItems}. */
@Mixin(ItemStackRenderState.LayerRenderState.class)
public interface LayerRenderStateAccessor {
	@Accessor("itemTransform")
	ItemTransform version$getItemTransform();
}
