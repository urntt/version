package com.urntt.version.gametest.mixin;

import net.minecraft.client.particle.SingleQuadParticle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the color of a particle. */
@Mixin(SingleQuadParticle.class)
public interface SingleQuadParticleAccessor {
	@Accessor("rCol")
	float versionTest$getRed();

	@Accessor("gCol")
	float versionTest$getGreen();

	@Accessor("bCol")
	float versionTest$getBlue();
}
