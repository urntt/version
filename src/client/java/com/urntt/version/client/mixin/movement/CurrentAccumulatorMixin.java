package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#WATER_CURRENT}: vanilla pushes a player by the average of the currents of the fluid blocks the player
 * is in, and every other entity by their sum, normalized ({@code EntityFluidInteraction.CurrentAccumulator.getImpulse}).
 * 1.8.9 ({@code World.method_0_294}, from {@code Entity.checkWaterState}) pushed every entity the second way, players
 * too. Only for the local player; {@code EntityFluidInteractionCurrentsMixin} keeps the flows of shallow water whole.
 */
@Mixin(targets = "net.minecraft.world.entity.EntityFluidInteraction$CurrentAccumulator")
public abstract class CurrentAccumulatorMixin {
	@ModifyExpressionValue(method = "getImpulse",
			at = @At(value = "CONSTANT", args = "classValue=net/minecraft/world/entity/player/Player"))
	private boolean version$normalizedCurrent(final boolean player, @Local(argsOnly = true) final Entity entity) {
		return player && !(entity instanceof LocalPlayer && VersionRules.clientIs(Features.WATER_CURRENT, GameVersion.V1_8_9));
	}
}
