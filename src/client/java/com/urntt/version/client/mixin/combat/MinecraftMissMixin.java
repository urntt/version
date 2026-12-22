package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#MISS_DELAY}: after a click that hits nothing, {@code Minecraft.startAttack} sets {@code missTime},
 * during which the attack key neither attacks nor mines. 1.7.10 only did so when there was no target at all or the
 * targeted block was already gone.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMissMixin {
	@Shadow
	public @Nullable HitResult hitResult;

	@ModifyExpressionValue(method = "startAttack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasMissTime()Z"))
	private boolean version$noDelayAfterMiss(final boolean hasMissTime) {
		return hasMissTime && !(this.hitResult != null && this.hitResult.getType() == HitResult.Type.MISS
				&& VersionRules.clientIs(Features.MISS_DELAY, GameVersion.V1_7_10));
	}
}
