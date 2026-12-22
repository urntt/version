package com.urntt.version.mixin.combat;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** How far an entity can move against the blocks around it. */
@Mixin(Entity.class)
public interface EntityCollideInvoker {
	@Invoker("collide")
	Vec3 version$collide(Vec3 movement);
}
