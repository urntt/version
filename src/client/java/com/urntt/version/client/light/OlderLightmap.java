package com.urntt.version.client.light;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import org.jspecify.annotations.Nullable;

/**
 * {@link Features#LIGHTMAP}: 1.8.9's colors of the 256 combinations of light from blocks and from the sky
 * ({@code GameRenderer.tickLightmap}), which the current release works out in a shader with other formulas.
 */
public final class OlderLightmap {
	/** The colors of this tick, block light first, or nothing for the current release's. */
	public static final RenderStateDataKey<int[]> COLORS = RenderStateDataKey.create(() -> "version: 1.8.9's colors of light");
	public static final int LEVELS = 16;

	private static final float DAY = 24000.0F;
	private static final float NOON = 0.25F;
	private static final float FULL_TURN = (float) (Math.PI * 2.0);
	private static final float DEGREES = 360.0F;
	/** How much light rain and thunder take from the sky, and what always stays of it. */
	private static final float WEATHER_TAKES = 5.0F / 16.0F;
	private static final float NIGHT = 0.2F;
	private static final float NIGHT_SKY = 0.05F;
	/** 1.8.9 made light from blocks 1.5 times as strong, where the current release takes 1.4. */
	private static final float BLOCK_FACTOR_ABOVE_CURRENT = 0.1F;
	/** A little of each color is a dark gray. */
	private static final float GRAY_PART = 0.04F;
	private static final float GRAY = 0.03F;
	private static final float[] BOSS = {0.7F, 0.6F, 0.6F};
	private static final float[] END = {0.22F, 0.28F, 0.25F};
	private static final float END_BLOCK_LIGHT = 0.75F;
	private static final int COLORS_PER_PIXEL = 3;

	private OlderLightmap() {
	}

	/** @param hasLightning whether the sky flashes */
	public static int @Nullable [] colors(final LightmapRenderState state, final ClientLevel level, final boolean hasLightning, final float sunAngle) {
		if (VersionRules.client(Features.LIGHTMAP) == GameVersion.CURRENT) {
			return null;
		}
		boolean isEnd = isEnd(level);
		float day = isEnd ? 1.0F : level.dimensionTypeRegistration().is(BuiltinDimensionTypes.NETHER) ? NIGHT : day(level, sunAngle);
		float skyFactor = hasLightning ? 1.0F : day * (1.0F - NIGHT_SKY) + NIGHT_SKY;
		float blockFactor = state.blockFactor + BLOCK_FACTOR_ABOVE_CURRENT;
		int[] colors = new int[LEVELS * LEVELS];
		float[] color = new float[COLORS_PER_PIXEL];
		for (int sky = 0; sky < LEVELS; sky++) {
			for (int block = 0; block < LEVELS; block++) {
				float fromBlocks = brightness(level, block) * blockFactor;
				mix(color, brightness(level, sky) * skyFactor, day, fromBlocks);
				if (isEnd) {
					brightenEnd(color, fromBlocks);
				}
				finish(color, state, isEnd);
				colors[sky * LEVELS + block] = ARGB.color((int) (color[0] * 255.0F), (int) (color[1] * 255.0F), (int) (color[2] * 255.0F));
			}
		}
		return colors;
	}

	private static boolean isEnd(final ClientLevel level) {
		return level.dimensionTypeRegistration().is(BuiltinDimensionTypes.END);
	}

	/** How bright a light is, from 0 to 1. Where 1.8.9's End was dark, a quarter always stays in the current release's. */
	public static float brightness(final ClientLevel level, final int light) {
		return isEnd(level) ? light / (LEVELS - 1.0F) / (4.0F - 3.0F * light / (LEVELS - 1.0F)) : Lightmap.getBrightness(level.dimensionType(), light);
	}

	/** How much of its light the sky has: 1 at noon, a fifth at night, less in rain and thunder. */
	private static float day(final ClientLevel level, final float sunAngle) {
		float light = Math.clamp(Mth.cos(angle(level, sunAngle) * FULL_TURN) * 2.0F + NIGHT, 0.0F, 1.0F);
		light *= 1.0F - level.getRainLevel(1.0F) * WEATHER_TAKES;
		light *= 1.0F - level.getThunderLevel(1.0F) * WEATHER_TAKES;
		return light * (1.0F - NIGHT) + NIGHT;
	}

	/** Which part of a turn after noon the sun has made. */
	private static float angle(final ClientLevel level, final float sunAngle) {
		if (level.dimensionType().defaultClock().isEmpty()) {
			return sunAngle / DEGREES;
		}
		float even = Mth.positiveModulo((Mth.positiveModulo(level.getDefaultClockTime(), (long) DAY) + 1.0F) / DAY - NOON, 1.0F);
		float slower = 1.0F - (float) ((Math.cos(even * Math.PI) + 1.0) / 2.0);
		return even + (slower - even) / 3.0F;
	}

	private static void mix(final float[] color, final float sky, final float day, final float block) {
		float skyRedAndGreen = sky * (day * 0.65F + 0.35F);
		color[0] = gray(skyRedAndGreen + block);
		color[1] = gray(skyRedAndGreen + green(block));
		color[2] = gray(sky + blue(block));
	}

	private static float green(final float block) {
		return block * ((block * 0.6F + 0.4F) * 0.6F + 0.4F);
	}

	private static float blue(final float block) {
		return block * (block * block * 0.6F + 0.4F);
	}

	private static void brightenEnd(final float[] color, final float block) {
		color[0] = END[0] + block * END_BLOCK_LIGHT;
		color[1] = END[1] + green(block) * END_BLOCK_LIGHT;
		color[2] = END[2] + blue(block) * END_BLOCK_LIGHT;
	}

	private static float gray(final float color) {
		return color * (1.0F - GRAY_PART) + GRAY;
	}

	/** A boss, Night Vision, and the brightness option. */
	private static void finish(final float[] color, final LightmapRenderState state, final boolean isEnd) {
		if (!isEnd) {
			for (int i = 0; i < COLORS_PER_PIXEL; i++) {
				color[i] = Mth.lerp(state.bossOverlayWorldDarkening, color[i], color[i] * BOSS[i]);
			}
		}
		float brighter = 1.0F / Math.max(color[0], Math.max(color[1], color[2]));
		for (int i = 0; i < COLORS_PER_PIXEL; i++) {
			float seen = Math.min(Mth.lerp(state.nightVisionEffectIntensity, color[i], color[i] * brighter), 1.0F);
			// 1.8.9 had no Darkness, which takes the same from every light.
			seen = Math.max(seen - state.darknessEffectScale, 0.0F);
			float missing = 1.0F - seen;
			float bright = 1.0F - missing * missing * missing * missing;
			color[i] = Math.clamp(gray(Mth.lerp(state.brightness, seen, bright)), 0.0F, 1.0F);
		}
	}

	/** The color of a place with the light, or white if the current release's colors are used, which nothing but its shader knows. */
	public static int color(final int light) {
		int[] colors = Minecraft.getInstance().gameRenderer.gameRenderState().lightmapRenderState.getData(COLORS);
		return colors == null ? -1 : colors[LightCoordsUtil.sky(light) * LEVELS + LightCoordsUtil.block(light)];
	}

	/** Where the sun is, in degrees after noon. */
	public static float sunAngle(final Camera camera, final float partialTicks) {
		return camera.attributeProbe().getValue(EnvironmentAttributes.SUN_ANGLE, partialTicks);
	}
}
