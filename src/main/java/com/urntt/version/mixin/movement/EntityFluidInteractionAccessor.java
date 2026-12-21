package com.urntt.version.mixin.movement;

import java.util.List;
import net.minecraft.world.entity.EntityFluidInteraction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * The fluids an entity is in, one tracker per fluid. The trackers' class is private, so they are handed out as
 * {@code Object}; each one implements {@link FluidTrackerAccessor}.
 */
@Mixin(EntityFluidInteraction.class)
public interface EntityFluidInteractionAccessor {
	@Accessor("fluidTrackers")
	List<Object> version$trackers();
}
