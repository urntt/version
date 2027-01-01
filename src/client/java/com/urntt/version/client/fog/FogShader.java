package com.urntt.version.client.fog;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.resources.Identifier;

/**
 * Two kinds of fog that the current release's shaders do not know. 1.8.9's fog of water and lava gets thicker by the same
 * share with each block instead of evenly, and it colored the clouds instead of making them see-through.
 *
 * <p>All shaders work the fog out with one function, which gets where the fog ends. Values there that vanilla never uses ask
 * for the older kinds. The game's own files stay as they are, also those of a resource pack: a line is put into them when
 * they are loaded.</p>
 */
public final class FogShader {
	private static final Identifier FOG = Identifier.withDefaultNamespace("fog.glsl");
	private static final Identifier CLOUDS = Identifier.withDefaultNamespace("shaders/core/clouds.fsh");
	/** Where an exponential fog ends: this times the distance after which a part of 1/e is still seen. */
	private static final float EXPONENTIAL = -1.0E-6F;
	/** Smaller than any exponential fog, and exact as a float. */
	private static final float COLORED_CLOUDS = -2.0F;
	/** Where an even fog is as thick as an exponential one, on average: this times the same distance. */
	private static final float EVEN = 2.0F;

	private static final Pattern FOG_VALUE = Pattern.compile("float\\s+linear_fog_value\\s*\\(\\s*float\\s+(\\w+)\\s*,\\s*float\\s+\\w+\\s*,\\s*float\\s+(\\w+)\\s*\\)\\s*\\{");
	private static final Pattern CLOUD_COLOR = Pattern.compile("fragColor\\s*=\\s*color\\s*;");

	/** Other mods with shaders of their own, which do not have these lines. */
	private static final boolean HAS_OTHER_SHADERS = FabricLoader.getInstance().isModLoaded("sodium") || FabricLoader.getInstance().isModLoaded("iris");

	private static volatile boolean knowsExponential;
	private static volatile boolean knowsClouds;

	private FogShader() {
	}

	/** @param id the name shaders include the file by */
	public static String addToInclude(final Identifier id, final String source) {
		if (!id.equals(FOG)) {
			return source;
		}
		Matcher function = FOG_VALUE.matcher(source);
		knowsExponential = function.find();
		if (!knowsExponential) {
			return source;
		}
		String distance = function.group(1);
		String end = function.group(2);
		return source.substring(0, function.end()) + String.format("""

			    if (%2$s == -2.0) {
			        return 0.0;
			    }
			    if (%2$s < 0.0 && %2$s > -1.0e-3) {
			        return 1.0 - exp(%1$s / (%2$s * 1.0e6));
			    }
			""", distance, end) + source.substring(function.end());
	}

	/** @param location the file of the shader */
	public static String addToShader(final Identifier location, final String source) {
		if (!location.equals(CLOUDS)) {
			return source;
		}
		Matcher color = CLOUD_COLOR.matcher(source);
		knowsClouds = color.find() && source.contains("vertexDistance") && source.contains("fog.glsl");
		return knowsClouds ? color.replaceFirst("""
				if (FogCloudsEnd == -2.0) {
				        color = apply_fog(color, vertexDistance, vertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
				    }
				    fragColor = color;""") : source;
	}

	private static boolean isReady() {
		return knowsExponential && !HAS_OTHER_SHADERS;
	}

	/** Fog that hides a share of {@code density} of what is left with each block, for blocks and the sky. */
	static void setExponential(final FogData fog, final float density) {
		fog.environmentalStart = 0.0F;
		fog.environmentalEnd = isReady() ? EXPONENTIAL / density : EVEN / density;
		fog.skyEnd = fog.environmentalEnd;
	}

	/** Clouds get the color of the fog, or fade out where it ends. */
	static void setCloudsColored(final FogData fog, final float end) {
		fog.cloudEnd = isReady() && knowsClouds ? COLORED_CLOUDS : end;
	}
}
