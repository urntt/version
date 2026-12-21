package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.movement.LegacyFluids;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#WATER_FALL} for players, on both sides: the server, which deals fall damage from what the client
 * reports, and the local player's own fall distance. After each move, vanilla multiplies the fall distance by the
 * fluids' fall distance multipliers ({@code EntityFluidInteraction.getFallDistanceMultiplier}): those of the fluids
 * the player is in, and 0 for water the move only passed through ({@code visitedFluidDuringMovement}, which the server
 * also traces along the reported move in {@code ServerPlayer.fallDamageResettingHack}). 1.8.9 only cleared the fall
 * distance in water the player was in at the start of a tick ({@code Entity.checkWaterState}), so the water passed
 * through is left out here.
 */
@Mixin(Entity.class)
public abstract class EntityFallMixin {
	@WrapOperation(method = "updateFallDistanceAndCheckFallDamage",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityFluidInteraction;getFallDistanceMultiplier()F"))
	private float version$waterPassedThrough(final EntityFluidInteraction fluids, final Operation<Float> original) {
		if ((Object) this instanceof Player player && (player.isLocalPlayer() || !player.level().isClientSide())
				&& VersionRules.is(Features.WATER_FALL, GameVersion.V1_8_9, player)) {
			return LegacyFluids.fallDistanceMultiplierInside(fluids);
		}
		return original.call(fluids);
	}
}
