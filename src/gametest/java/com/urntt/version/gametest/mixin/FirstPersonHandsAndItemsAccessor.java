package com.urntt.version.gametest.mixin;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: how high the first-person main hand is, from 0 (lowered) to 1 (up). */
@Mixin(FirstPersonHandsAndItems.class)
public interface FirstPersonHandsAndItemsAccessor {
	@Accessor("mainHandHeight")
	float versionTest$getMainHandHeight();
}
