package com.urntt.version.client.mixin.texture;

import com.urntt.version.client.VersionClient;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.ReloadInstance;
import net.minecraft.server.packs.resources.ReloadableResourceManager;
import net.minecraft.util.Unit;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Adds the older textures to the packs that the game loads its resources from. */
@Mixin(ReloadableResourceManager.class)
public abstract class PackOrderMixin {
	@ModifyVariable(method = "createReload", at = @At("HEAD"), argsOnly = true)
	private List<PackResources> version$addLegacyTextures(final List<PackResources> packs) {
		return VersionClient.textures().withLegacyTextures(packs);
	}

	@Inject(method = "createReload", at = @At("RETURN"))
	private void version$usePacks(final Executor backgroundExecutor, final Executor mainThreadExecutor, final CompletableFuture<Unit> initialTask,
			final List<PackResources> resourcePacks, final CallbackInfoReturnable<ReloadInstance> cir) {
		VersionClient.textures().packsChanged();
	}
}
