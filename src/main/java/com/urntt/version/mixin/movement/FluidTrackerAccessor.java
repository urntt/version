package com.urntt.version.mixin.movement;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * What an entity's tracker of one fluid holds: how high the fluid reaches above the entity's feet (above 0 means the
 * entity is in it), the last fluid block found in this tick (none until one is), whether the eyes are in the fluid,
 * and whether the entity's last movement passed through it.
 */
@Mixin(targets = "net.minecraft.world.entity.EntityFluidInteraction$Tracker")
public interface FluidTrackerAccessor {
	@Accessor("fluidType")
	Holder<Fluid> version$fluidType();

	@Accessor("height")
	double version$height();

	@Accessor("height")
	void version$setHeight(double height);

	@Accessor("pos")
	@Nullable BlockPos version$pos();

	@Accessor("eyesInside")
	void version$setEyesInside(boolean eyesInside);

	@Accessor("touchedWhileMoving")
	void version$setTouchedWhileMoving(boolean touchedWhileMoving);
}
