package com.urntt.version.gametest.mixin;

import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the particles of one kind. */
@Mixin(ParticleGroup.class)
public interface ParticleGroupAccessor {
	@Accessor("particles")
	Queue<? extends Particle> versionTest$getParticles();
}
