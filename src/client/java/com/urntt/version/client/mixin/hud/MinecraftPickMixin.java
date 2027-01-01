package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacySwaps;
import com.urntt.version.feature.Features;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#PICK_INVENTORY}: 1.8.9 decided on the client what the middle mouse button picks. */
@Mixin(Minecraft.class)
public abstract class MinecraftPickMixin {
	@Inject(method = "pickBlockOrEntity", at = @At("HEAD"), cancellable = true)
	private void version$pick(final CallbackInfo ci) {
		if (LegacySwaps.pick((Minecraft) (Object) this)) {
			ci.cancel();
		}
	}
}
