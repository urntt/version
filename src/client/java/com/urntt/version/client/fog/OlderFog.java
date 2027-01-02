package com.urntt.version.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.BlindnessFogEnvironment;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.material.FogType;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * 1.8.9's fog ({@code GameRenderer.renderFog} and {@code updateFog} there): {@link Features#DISTANCE_FOG},
 * {@link Features#NETHER_FOG}, {@link Features#LAVA_FOG}, {@link Features#WATER_FOG}, and its part of
 * {@link Features#RAIN_FOG}.
 *
 * <p>The current release has two fogs, of which the thicker one counts: that of the air, water, or lava, and that of the
 * distance. 1.8.9 only had one at a time. The first of the two is measured to the camera, as 1.8.9's was, so that one becomes
 * 1.8.9's.</p>
 */
public final class OlderFog {
	private static final BlindnessFogEnvironment BLINDNESS = new BlindnessFogEnvironment();

	/** Fog that nobody sees. */
	private static final float NOWHERE = Float.MAX_VALUE;
	/** 1.8.9 hid the last quarter of the view distance. */
	private static final float DISTANCE_START = 0.75F;
	/** Less fog of rain than this is none. The current release never quite ends it. */
	private static final float LEAST_RAIN_FOG = 1.0E-3F;
	private static final float THICK_START = 0.05F;
	private static final float THICK_END = 0.5F;
	private static final float THICK_DISTANCE = 192.0F;

	private static final float LAVA_DENSITY = 2.0F;
	private static final float WATER_DENSITY = 0.1F;
	private static final float RESPIRATION_CLEARS = 0.03F;
	private static final float WATER_BREATHING_DENSITY = 0.01F;
	private static final float WATER_BREATHING_DENSITY_1_7_10 = 0.05F;
	private static final float WATER_RED_AND_GREEN = 0.02F;
	private static final float WATER_BLUE = 0.2F;
	private static final float RESPIRATION_COLOR = 0.2F;
	private static final float WATER_BREATHING_COLOR = 0.6F;
	private static final float RESPIRATION_COLOR_WITH_WATER_BREATHING = 0.3F;

	private OlderFog() {
	}

	/** Whether the fog of the water around the camera is an older version's. */
	public static boolean isInOlderWater(final FogType type) {
		return type == FogType.WATER && VersionRules.client(Features.WATER_FOG) != GameVersion.CURRENT;
	}

	public static boolean isInOlderLava(final FogType type) {
		return type == FogType.LAVA && VersionRules.client(Features.LAVA_FOG) != GameVersion.CURRENT;
	}

	/** The color before it gets darker near the bottom of the world, with blindness, or with a boss. */
	public static Vector3fc color(final Vector3fc current, final Camera camera, final float partialTicks) {
		FogType type = camera.getFogType();
		Vector3fc color = isInOlderWater(type) ? waterColor(camera.entity()) : current;
		if (type == FogType.NONE || isInOlderWater(type) || isInOlderLava(type)) {
			float light = FogLight.brightness(partialTicks);
			if (light < 1.0F) {
				return new Vector3f(color).mul(light);
			}
		}
		return color;
	}

	private static Vector3fc waterColor(final Entity viewer) {
		float added = respiration(viewer) * RESPIRATION_COLOR;
		if (has(viewer, MobEffects.WATER_BREATHING) && VersionRules.client(Features.WATER_FOG) == GameVersion.V1_8_9) {
			added = added * RESPIRATION_COLOR_WITH_WATER_BREATHING + WATER_BREATHING_COLOR;
		}
		return new Vector3f(WATER_RED_AND_GREEN + added, WATER_RED_AND_GREEN + added, WATER_BLUE + added);
	}

	/** Changes the fog that the current release has set up. {@link #changeAir} has already done so for that of the air. */
	public static void change(final FogData fog, final Camera camera, final ClientLevel level, final float distance, final DeltaTracker deltaTracker) {
		FogType type = camera.getFogType();
		Entity viewer = camera.entity();
		if (VersionRules.client(Features.NETHER_FOG) != GameVersion.CURRENT) {
			fog.shouldCreateBossFog = false;
		}
		if (isInOlderLava(type)) {
			// Blindness went first.
			if (has(viewer, MobEffects.BLINDNESS)) {
				BLINDNESS.setupFog(fog, camera, level, distance, deltaTracker);
			} else {
				FogShader.setExponential(fog, LAVA_DENSITY);
				FogShader.setCloudsColored(fog, 1.0F / LAVA_DENSITY);
			}
			clearDistance(fog);
		} else if (isInOlderWater(type) && !hidesView(viewer)) {
			float density = waterDensity(viewer);
			FogShader.setExponential(fog, density);
			FogShader.setCloudsColored(fog, 1.0F / density);
			clearDistance(fog);
		} else if (type != FogType.NONE || hidesView(viewer)) {
			if (VersionRules.client(Features.DISTANCE_FOG) != GameVersion.CURRENT) {
				setDistance(fog, distance);
			}
		} else if (isThick(level) && VersionRules.client(Features.NETHER_FOG) != GameVersion.CURRENT) {
			if (VersionRules.client(Features.DISTANCE_FOG) != GameVersion.CURRENT) {
				clearDistance(fog);
			}
		} else if (VersionRules.client(Features.DISTANCE_FOG) != GameVersion.CURRENT) {
			if (fog.environmentalEnd == NOWHERE) {
				// Nothing else is in the way, so this is the fog that is measured to the camera.
				fog.environmentalStart = distance * DISTANCE_START;
				fog.environmentalEnd = distance;
				clearDistance(fog);
			} else {
				setDistance(fog, distance);
			}
		}
		if (type == FogType.NONE && !hidesView(viewer)) {
			VoidFog.change(fog, camera, level, distance, deltaTracker.getGameTimeDeltaPartialTick(false));
		}
	}

	/** @param rain how much of the fog of rain there is, from 0 to 1 */
	public static void changeAir(final FogData fog, final Camera camera, final ClientLevel level, final float distance, final float rain, final boolean isBossFog,
			final float partialTicks) {
		if (isThick(level) && VersionRules.client(Features.NETHER_FOG) != GameVersion.CURRENT) {
			fog.environmentalStart = distance * THICK_START;
			fog.environmentalEnd = Math.min(distance, THICK_DISTANCE) * THICK_END;
			fog.skyEnd = fog.environmentalEnd;
			return;
		}
		if (VersionRules.client(Features.DISTANCE_FOG) == GameVersion.CURRENT || isBossFog) {
			return;
		}
		fog.skyEnd = distance;
		FogShader.setCloudsColored(fog, distance);
		boolean isHazeOnly = camera.attributeProbe().getValue(EnvironmentAttributes.FOG_START_DISTANCE, partialTicks)
				.equals(EnvironmentAttributes.FOG_START_DISTANCE.defaultValue())
				&& camera.attributeProbe().getValue(EnvironmentAttributes.FOG_END_DISTANCE, partialTicks).equals(EnvironmentAttributes.FOG_END_DISTANCE.defaultValue());
		if (isHazeOnly) {
			if (rain > LEAST_RAIN_FOG) {
				// 1.8.9's air was clear, so its fog has to come with the rain: a part of the fog there is during all of it.
				fog.environmentalEnd = fog.environmentalStart + (fog.environmentalEnd - fog.environmentalStart) / rain;
			} else {
				fog.environmentalStart = NOWHERE;
				fog.environmentalEnd = NOWHERE;
			}
		}
	}

	private static void setDistance(final FogData fog, final float distance) {
		fog.renderDistanceStart = distance * DISTANCE_START;
		fog.renderDistanceEnd = distance;
	}

	private static void clearDistance(final FogData fog) {
		fog.renderDistanceStart = NOWHERE;
		fog.renderDistanceEnd = NOWHERE;
	}

	/** The Nether and the End. */
	private static boolean isThick(final ClientLevel level) {
		return level.dimensionTypeRegistration().is(BuiltinDimensionTypes.NETHER) || level.dimensionTypeRegistration().is(BuiltinDimensionTypes.END);
	}

	private static float waterDensity(final Entity viewer) {
		if (has(viewer, MobEffects.WATER_BREATHING)) {
			return VersionRules.client(Features.WATER_FOG) == GameVersion.V1_7_10 ? WATER_BREATHING_DENSITY_1_7_10 : WATER_BREATHING_DENSITY;
		}
		return WATER_DENSITY - respiration(viewer) * RESPIRATION_CLEARS;
	}

	private static int respiration(final Entity viewer) {
		if (!(viewer instanceof LivingEntity living)) {
			return 0;
		}
		Holder<Enchantment> respiration = viewer.registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.RESPIRATION);
		return EnchantmentHelper.getItemEnchantmentLevel(respiration, living.getItemBySlot(EquipmentSlot.HEAD));
	}

	/** Effects that have a fog of their own, which goes before that of water in all versions. */
	private static boolean hidesView(final Entity viewer) {
		return has(viewer, MobEffects.BLINDNESS) || has(viewer, MobEffects.DARKNESS);
	}

	private static boolean has(final Entity viewer, final Holder<MobEffect> effect) {
		return viewer instanceof LivingEntity living && living.hasEffect(effect);
	}
}
