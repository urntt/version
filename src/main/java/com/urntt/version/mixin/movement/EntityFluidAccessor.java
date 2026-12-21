package com.urntt.version.mixin.movement;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The fluids an entity is in, which the server marks when a reported move passes through one. */
@Mixin(Entity.class)
public interface EntityFluidAccessor {
	@Accessor("fluidInteraction")
	EntityFluidInteraction version$fluidInteraction();
}
