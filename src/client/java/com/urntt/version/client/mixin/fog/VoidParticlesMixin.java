package com.urntt.version.client.mixin.fog;

import com.urntt.version.client.fog.VoidFog;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The particles of {@link VoidFog}. */
@Mixin(ClientLevel.class)
public abstract class VoidParticlesMixin {
	@Inject(method = "animateTick", at = @At("RETURN"))
	private void version$addVoidParticles(final int x, final int y, final int z, final CallbackInfo info) {
		ClientLevel level = (ClientLevel) (Object) this;
		VoidFog.addParticles(level, level.getRandom());
	}
}
