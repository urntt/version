package com.urntt.version.client.mixin.boat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BOATS}: who rows one of 1.8.9's boats has both hands free. */
@Mixin(LocalPlayer.class)
public abstract class FreeHandsMixin {
	@Shadow
	private boolean handsBusy;

	@Inject(method = "rideTick", at = @At("TAIL"))
	private void version$freeHands(final CallbackInfo ci) {
		if (VersionRules.clientIs(Features.BOATS, GameVersion.V1_8_9)) {
			this.handsBusy = false;
		}
	}
}
