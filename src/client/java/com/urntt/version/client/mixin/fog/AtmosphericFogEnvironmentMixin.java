package com.urntt.version.client.mixin.fog;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.client.fog.OlderFog;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The fog of the air: {@link Features#RAIN_FOG}, {@link Features#NETHER_FOG}, and {@link Features#DISTANCE_FOG}, see {@link OlderFog}. */
@Mixin(AtmosphericFogEnvironment.class)
public abstract class AtmosphericFogEnvironmentMixin {
	@Shadow
	private float rainFogMultiplier;

	/** Rain only changed the color of 1.8.9's fog. */
	@ModifyExpressionValue(method = "setupFog", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/renderer/fog/environment/AtmosphericFogEnvironment;rainFogMultiplier:F"))
	private float version$rain(final float rain) {
		return VersionRules.client(Features.RAIN_FOG) == GameVersion.CURRENT ? rain : 0.0F;
	}

	/** 1.8.9's bosses only darkened the color. */
	@ModifyExpressionValue(method = "setupFog", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/BossHealthOverlay;shouldCreateWorldFog()Z"))
	private boolean version$bossFog(final boolean createsFog) {
		return createsFog && version$hasCurrentThickFog();
	}

	@Inject(method = "setupFog", at = @At("RETURN"))
	private void version$changeAir(final FogData fog, final Camera camera, final ClientLevel level, final float renderDistance, final DeltaTracker deltaTracker,
			final CallbackInfo info) {
		float rain = VersionRules.client(Features.RAIN_FOG) == GameVersion.CURRENT ? this.rainFogMultiplier : 0.0F;
		boolean isBossFog = version$hasCurrentThickFog() && Minecraft.getInstance().gui.hud.getBossOverlay().shouldCreateWorldFog();
		OlderFog.changeAir(fog, camera, level, renderDistance, rain, isBossFog, deltaTracker.getGameTimeDeltaPartialTick(false));
	}

	@Unique
	private static boolean version$hasCurrentThickFog() {
		return VersionRules.client(Features.NETHER_FOG) == GameVersion.CURRENT;
	}
}
