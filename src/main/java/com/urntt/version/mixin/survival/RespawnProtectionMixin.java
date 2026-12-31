package com.urntt.version.mixin.survival;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@link Features#RESPAWN_PROTECTION}: vanilla keeps players from harm until their client has loaded the world. 1.8.9
 * ({@code ServerPlayerEntity.damage}) did so for 60 ticks after they had appeared, but not from falls on dedicated servers
 * where players may hurt each other.
 */
@Mixin(ServerPlayer.class)
public abstract class RespawnProtectionMixin {
	/** The game makes a new object for each respawn. */
	@Unique
	private int version$protectedTicks = 60;

	@Inject(method = "tick", at = @At("HEAD"))
	private void version$countProtection(final CallbackInfo ci) {
		if (this.version$protectedTicks > 0) {
			this.version$protectedTicks--;
		}
	}

	@Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
	private void version$protect(final ServerLevel level, final DamageSource source, final float damage, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$protectedTicks > 0 && VersionRules.server(Features.RESPAWN_PROTECTION) == GameVersion.V1_8_9
				&& !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
				&& !(source.is(DamageTypeTags.IS_FALL) && level.getServer().isDedicatedServer() && level.isPvpAllowed())) {
			cir.setReturnValue(false);
		}
	}
}
