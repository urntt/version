package com.urntt.version.gametest.mixin;

import java.util.Map;
import java.util.Queue;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleGroup;
import net.minecraft.client.particle.ParticleRenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the particles there are, and those that the next tick adds. */
@Mixin(ParticleEngine.class)
public interface ParticleEngineAccessor {
	@Accessor("particlesToAdd")
	Queue<Particle> versionTest$getNew();

	@Accessor("particles")
	Map<ParticleRenderType, ParticleGroup<?>> versionTest$getGroups();
}
