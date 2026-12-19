package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.SilentServer;
import com.urntt.version.network.VersionNetworking;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Test only: lets {@link SilentServer} stop the server from sending suggestions. */
@Mixin(VersionNetworking.class)
public abstract class VersionNetworkingMixin {
	@Inject(method = "sendSuggestions", at = @At("HEAD"), cancellable = true)
	private static void versionTest$silence(final ServerPlayer player, final CallbackInfo ci) {
		if (SilentServer.enabled) {
			ci.cancel();
		}
	}
}
