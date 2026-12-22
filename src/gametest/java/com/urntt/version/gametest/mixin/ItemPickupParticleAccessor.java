package com.urntt.version.gametest.mixin;

import net.minecraft.client.particle.ItemPickupParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemPickupParticle.class)
public interface ItemPickupParticleAccessor {
	@Accessor("targetY")
	double version$getTargetY();
}
