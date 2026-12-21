package com.urntt.version.client.mixin.hud;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a container screen's image is, for {@code LegacyInventoryEffects}. */
@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
	@Accessor("leftPos")
	int version$getLeftPos();

	@Accessor("leftPos")
	void version$setLeftPos(int leftPos);

	@Accessor("topPos")
	int version$getTopPos();

	@Accessor("imageWidth")
	int version$getImageWidth();
}
