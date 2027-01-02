package com.urntt.version.client.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;

/**
 * What 1.7.10 had at the bottom of the world: {@link Features#VOID_FOG}, which closes in on whoever is down there without
 * light from the sky ({@code GameRenderer.setupFog} there), and {@link Features#VOID_PARTICLES}, gray specks in the lowest
 * blocks ({@code ClientWorld.doRandomDisplayTicks} there). 1.8 removed both.
 */
public final class VoidFog {
	/** Less than this hides nothing. */
	private static final float CLEAR = 1.0F;
	private static final float SKY_LIGHTS = 16.0F;
	private static final double ADDED_HEIGHT = 4.0;
	private static final double HEIGHTS = 32.0;
	private static final float LONGEST = 100.0F;
	private static final float SHORTEST = 5.0F;
	/** 1.7.10's fog of the distance started after this part of the way, and so did this one. */
	private static final float START = 0.75F;
	/** What part of its height an entity looked for the light at. */
	private static final double LIGHT_HEIGHT = 0.66;
	/** 1.7.10's own player was where the eyes are, all others where the feet are. */
	private static final double OWN_EYES = 1.62;
	/** From how far above the bottom of the world on the color of the fog gets darker in a superflat world. */
	private static final float SUPERFLAT_DARKNESS = 1.0F;

	private static final int TRIES = 1000;
	private static final int REACH = 16;
	private static final int HIGHEST = 8;

	private VoidFog() {
	}

	/** In the air, nothing hides more. */
	static void change(final FogData fog, final Camera camera, final ClientLevel level, final float distance, final float partialTicks) {
		float end = end(level, camera.entity(), distance, partialTicks);
		if (end < distance) {
			fog.environmentalStart = end * START;
			fog.environmentalEnd = end;
			fog.skyEnd = end;
			FogShader.setCloudsColored(fog, end);
		}
	}

	/** How far the player sees through it, if not as far as without it. */
	private static float end(final ClientLevel level, final Entity viewer, final float distance, final float partialTicks) {
		if (VersionRules.client(Features.VOID_FOG) != GameVersion.V1_7_10 || !isIn(level) || seesThrough(viewer)) {
			return distance;
		}
		double y = Mth.lerp(partialTicks, viewer.yo, viewer.getY()) + (viewer == Minecraft.getInstance().player ? OWN_EYES : 0.0);
		BlockPos light = BlockPos.containing(viewer.getX(), viewer.getY() + viewer.getBbHeight() * LIGHT_HEIGHT, viewer.getZ());
		float visible = (float) (LightCoordsUtil.sky(LightCoordsUtil.getLightCoords(level, light)) / SKY_LIGHTS + (y - level.getMinY() + ADDED_HEIGHT) / HEIGHTS);
		if (visible >= CLEAR) {
			return distance;
		}
		visible = Math.max(visible, 0.0F);
		return Math.min(distance, Math.max(LONGEST * visible * visible, SHORTEST));
	}

	/** After the game's search for blocks around the player that show something, which takes place in each tick. */
	public static void addParticles(final ClientLevel level, final RandomSource random) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null || VersionRules.client(Features.VOID_PARTICLES) != GameVersion.V1_7_10 || !isIn(level)) {
			return;
		}
		int bottom = level.getMinY();
		int y = Mth.floor(player.getY() + OWN_EYES);
		if (y - REACH >= bottom + HIGHEST) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int i = 0; i < TRIES; i++) {
			pos.set(player.getBlockX() + around(random), y + around(random), player.getBlockZ() + around(random));
			if (level.getBlockState(pos).isAir() && random.nextInt(HIGHEST) > pos.getY() - bottom) {
				// Mycelium still has the same specks.
				level.addParticle(ParticleTypes.MYCELIUM, pos.getX() + random.nextFloat(), pos.getY() + random.nextFloat(), pos.getZ() + random.nextFloat(),
						0.0, 0.0, 0.0);
			}
		}
	}

	private static int around(final RandomSource random) {
		return random.nextInt(REACH) - random.nextInt(REACH);
	}

	/** Not in a superflat world, all of which is near the bottom, nor where 1.7.10 had no sky. */
	private static boolean isIn(final ClientLevel level) {
		return level.getLevelData().voidDarknessOnsetRange() > SUPERFLAT_DARKNESS && level.dimensionType().hasSkyLight()
				&& !level.dimensionTypeRegistration().is(BuiltinDimensionTypes.END);
	}

	/** 1.7.10 spared players in creative mode, and had no spectators yet. */
	private static boolean seesThrough(final Entity viewer) {
		return viewer instanceof Player player && (player.isCreative() || player.isSpectator());
	}
}
