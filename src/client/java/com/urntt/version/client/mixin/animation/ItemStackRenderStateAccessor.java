package com.urntt.version.client.mixin.animation;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The layers of an item's render state, for {@code LegacyHeldItems}. */
@Mixin(ItemStackRenderState.class)
public interface ItemStackRenderStateAccessor {
	@Accessor("activeLayerCount")
	int version$getActiveLayerCount();

	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] version$getLayers();
}
