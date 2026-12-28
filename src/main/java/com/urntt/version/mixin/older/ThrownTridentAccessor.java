package com.urntt.version.mixin.older;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Tells how strongly a trident comes back, which clients need to know to show that. */
@Mixin(ThrownTrident.class)
public interface ThrownTridentAccessor {
	@Accessor("ID_LOYALTY")
	static EntityDataAccessor<Byte> version$loyalty() {
		throw new AssertionError();
	}
}
