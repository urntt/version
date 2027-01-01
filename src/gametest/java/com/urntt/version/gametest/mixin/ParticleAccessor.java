package com.urntt.version.gametest.mixin;

import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: where a particle is. */
@Mixin(Particle.class)
public interface ParticleAccessor {
	@Accessor("x")
	double versionTest$getX();

	@Accessor("y")
	double versionTest$getY();

	@Accessor("z")
	double versionTest$getZ();
}
