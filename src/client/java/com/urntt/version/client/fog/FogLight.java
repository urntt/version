package com.urntt.version.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.client.light.OlderLightmap;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/**
 * {@link Features#DARK_FOG}: in 1.8.9, the fog followed the light at the player ({@code GameRenderer.tick}), but a share of it
 * as large as the view distance divided by 32 chunks stayed. 1.7.10 divided by 16.
 */
public final class FogLight {
	private static final float CHANGE = 0.1F;
	private static final float CHUNKS_1_8_9 = 32.0F;
	private static final float CHUNKS_1_7_10 = 16.0F;

	private static float previous = 1.0F;
	private static float brightness = 1.0F;

	private FogLight() {
	}

	/** After each of the client's ticks. */
	public static void tick(final Minecraft client) {
		if (client.level == null || client.getCameraEntity() == null) {
			previous = 1.0F;
			brightness = 1.0F;
			return;
		}
		GameVersion version = VersionRules.client(Features.DARK_FOG);
		if (client.isPaused() || version == GameVersion.CURRENT) {
			// Should it be chosen, it starts as in a new world.
			previous = version == GameVersion.CURRENT ? 1.0F : brightness;
			brightness = previous;
			return;
		}
		BlockPos feet = client.getCameraEntity().blockPosition();
		// 1.8.9's client knew no darker light for the sky at night.
		float light = OlderLightmap.brightness(client.level, client.level.getMaxLocalRawBrightness(feet, 0));
		float always = Math.min(client.options.renderDistance().get() / (version == GameVersion.V1_7_10 ? CHUNKS_1_7_10 : CHUNKS_1_8_9), 1.0F);
		previous = brightness;
		brightness += (Mth.lerp(always, light, 1.0F) - brightness) * CHANGE;
	}

	/** How bright the fog's color is, from 0 to 1. */
	static float brightness(final float partialTicks) {
		return VersionRules.client(Features.DARK_FOG) == GameVersion.CURRENT ? 1.0F : Mth.lerp(partialTicks, previous, brightness);
	}
}
