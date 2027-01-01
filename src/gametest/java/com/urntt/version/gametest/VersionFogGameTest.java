package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.teleport;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.mojang.blaze3d.platform.NativeImage;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.function.DoubleUnaryOperator;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.util.ARGB;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.Vec3;

/** Where fog starts and ends, how thick it is, and which color it has: what the game computes for a frame, and pictures of it. */
public final class VersionFogGameTest implements FabricClientGameTest {
	private static final BlockPos PLACE = new BlockPos(8, -20, 8);
	/** Behind the player, so that nothing takes light from the place. */
	private static final BlockPos TANK = PLACE.offset(0, 30, -48);
	private static final BlockPos LAVA = TANK.above(30);
	private static final BlockPos CAVE = TANK.above(50);
	/** After this, changes of 10 or 20 percent in each tick are complete. */
	private static final int SETTLED_TICKS = 100;
	private static final int NEAR = 6;
	private static final int FAR_IN_WATER = 14;
	private static final int FAR_IN_AIR = 29;
	private static final int EFFECT_SECONDS = 1000;
	private static final int PATCH = 3;
	/** Bubbles and other particles in the water can come in between. */
	private static final double PRECISION = 0.06;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("gamerule random_tick_speed 0");
			server.runCommand("time set noon");
			setDistance(context, 8);
			build(context, server);
			air(context, server);
			boss(context, server);
			pictures(context);
			water(context, server);
			lava(context, server);
			dark(context, server);
			otherDimensions(context, server);
		}
		context.restoreDefaultGameOptions();
		TestSupport.resetConfig(context);
	}

	private static void build(final ClientGameTestContext context, final TestServerContext server) {
		fill(server, PLACE.offset(-3, -1, -3), PLACE.offset(3, -1, 3), "stone");
		targets(server, PLACE, NEAR, FAR_IN_AIR);
		fill(server, TANK.offset(-7, -1, -2), TANK.offset(7, 5, FAR_IN_WATER + 2), "glass");
		fill(server, TANK.offset(-6, 0, -1), TANK.offset(6, 4, FAR_IN_WATER + 1), "water");
		targets(server, TANK, NEAR, FAR_IN_WATER);
		fill(server, LAVA.offset(-1, -1, -1), LAVA.offset(1, 3, 1), "glass");
		fill(server, LAVA, LAVA.above(2), "lava");
		fill(server, CAVE.offset(-1, -1, -1), CAVE.offset(1, 3, 1), "stone");
		fill(server, CAVE, CAVE.above(2), "air");
		teleport(context, server, Vec3.atBottomCenterOf(PLACE), 0.0F);
	}

	/** A white and a black square next to each other, near on the left and far on the right, as high as the eyes. */
	private static void targets(final TestServerContext server, final BlockPos place, final int near, final int far) {
		fill(server, place.offset(4, 1, near), place.offset(5, 2, near), "white_concrete");
		fill(server, place.offset(2, 1, near), place.offset(3, 2, near), "black_concrete");
		fill(server, place.offset(-3, 1, far), place.offset(-2, 2, far), "white_concrete");
		fill(server, place.offset(-5, 1, far), place.offset(-4, 2, far), "black_concrete");
	}

	private static void setDistance(final ClientGameTestContext context, final int chunks) {
		context.runOnClient(client -> client.options.renderDistance().set(chunks));
		context.waitTicks(5);
	}

	// What the game computes

	/** The fog of the last frame. */
	private static FogData fog(final ClientGameTestContext context) {
		context.waitTicks(2);
		return context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData);
	}

	private static String describe(final ClientGameTestContext context) {
		FogData fog = fog(context);
		return "air " + range(fog.environmentalStart, fog.environmentalEnd) + ", distance " + range(fog.renderDistanceStart, fog.renderDistanceEnd) + ", sky "
				+ end(fog.skyEnd) + ", clouds " + end(fog.cloudEnd);
	}

	private static String range(final float start, final float end) {
		return end == Float.MAX_VALUE ? "none" : end < 0.0F ? end(end) : String.format("%.1f to %.1f", Math.round(start * 10.0F) / 10.0F, end);
	}

	private static String end(final float end) {
		// Ends below 0 are what the shader takes for something else.
		return end == -2.0F ? "colored" : end < 0.0F ? String.format("%.2f thick", -1.0E-6F / end) : String.format("%.1f", end);
	}

	private static String color(final ClientGameTestContext context) {
		FogData fog = fog(context);
		return String.format("%.2f %.2f %.2f", fog.color.x, fog.color.y, fog.color.z);
	}

	private static void air(final ClientGameTestContext context, final TestServerContext server) {
		compare(context, Features.DISTANCE_FOG, "the fog with a view distance of 8 chunks", () -> describe(context),
				"air 96.0 to 128.0, distance none, sky 128.0, clouds colored", "air 0.0 to 1024.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0");
		setDistance(context, 2);
		compare(context, Features.DISTANCE_FOG, "the fog with a view distance of 2 chunks", () -> describe(context),
				"air 24.0 to 32.0, distance none, sky 32.0, clouds colored", "air 0.0 to 1024.0, distance 28.0 to 32.0, sky 32.0, clouds 2048.0");
		setDistance(context, 8);
		server.runCommand("weather rain");
		context.waitFor(client -> client.level.getRainLevel(1.0F) == 1.0F);
		context.waitTicks(40);
		compare(context, Features.RAIN_FOG, "the fog in rain", () -> describe(context), "air 0.0 to 1024.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0",
				"air -160.0 to 768.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0");
		setVersion(context, Features.DISTANCE_FOG, GameVersion.V1_8_9);
		compare(context, Features.RAIN_FOG, "the fog in rain with 1.8.9's distance", () -> describe(context),
				"air 96.0 to 128.0, distance none, sky 128.0, clouds colored", "air -160.0 to 768.0, distance 96.0 to 128.0, sky 128.0, clouds colored");
		server.runCommand("weather clear");
		context.waitFor(client -> client.level.getRainLevel(1.0F) == 0.0F);
		context.waitTicks(40);
		// Nothing is left of the fog of rain, although the game never quite ends it.
		String dry = describe(context);
		check(dry.equals("air 96.0 to 128.0, distance none, sky 128.0, clouds colored"), "after the rain, 1.8.9's fog should be as before, was: " + dry);
		setVersion(context, Features.DISTANCE_FOG, GameVersion.CURRENT);
	}

	/** A bar whose boss makes fog, as those of the Wither and the dragon. */
	private static void boss(final ClientGameTestContext context, final TestServerContext server) {
		ServerBossEvent bar = server.computeOnServer(minecraft -> {
			ServerBossEvent event = new ServerBossEvent(new UUID(0L, 5L), Component.literal("Boss"), BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
			event.setCreateWorldFog(true);
			event.addPlayer(minecraft.getPlayerList().getPlayers().getFirst());
			return event;
		});
		waitForServer(context, server, 2);
		compare(context, Features.NETHER_FOG, "the fog of a boss", () -> describe(context), "air 0.0 to 1024.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0",
				"air 0.0 to 96.0, distance 115.2 to 128.0, sky 96.0, clouds 96.0");
		compare(context, Features.NETHER_FOG, "whether the sky is hidden from a boss", () -> String.valueOf(fog(context).shouldCreateBossFog), "false", "true");
		server.runOnServer(minecraft -> bar.removeAllPlayers());
		waitForServer(context, server, 2);
	}

	private static void otherDimensions(final ClientGameTestContext context, final TestServerContext server) {
		travel(context, server, "the_nether", new BlockPos(8, 100, 8));
		compare(context, Features.NETHER_FOG, "the fog in the Nether", () -> describe(context), "air 6.4 to 64.0, distance 115.2 to 128.0, sky 64.0, clouds 2048.0",
				"air 10.0 to 96.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0");
		setVersion(context, Features.DISTANCE_FOG, GameVersion.V1_8_9);
		compare(context, Features.NETHER_FOG, "the fog in the Nether with 1.8.9's distance", () -> describe(context), "air 6.4 to 64.0, distance none, sky 64.0, "
				+ "clouds 2048.0", "air 10.0 to 96.0, distance 96.0 to 128.0, sky 128.0, clouds colored");
		setVersion(context, Features.DISTANCE_FOG, GameVersion.CURRENT);
		setDistance(context, 2);
		compare(context, Features.NETHER_FOG, "the fog in the Nether with a view distance of 2 chunks", () -> describe(context),
				"air 1.6 to 16.0, distance 28.0 to 32.0, sky 16.0, clouds 2048.0", "air 10.0 to 96.0, distance 28.0 to 32.0, sky 32.0, clouds 2048.0");
		// Far from the dragon.
		travel(context, server, "the_end", new BlockPos(1000, 100, 8));
		setDistance(context, 8);
		compare(context, Features.NETHER_FOG, "the fog in the End", () -> describe(context), "air 6.4 to 64.0, distance 115.2 to 128.0, sky 64.0, clouds 2048.0",
				"air 0.0 to 1024.0, distance 115.2 to 128.0, sky 128.0, clouds 2048.0");
	}

	static void travel(final ClientGameTestContext context, final TestServerContext server, final String dimension, final BlockPos place) {
		server.runCommand("execute in minecraft:" + dimension + " run fill " + (place.getX() - 1) + " " + (place.getY() - 1) + " " + (place.getZ() - 1) + " "
				+ (place.getX() + 1) + " " + (place.getY() + 2) + " " + (place.getZ() + 1) + " obsidian hollow");
		server.runCommand("execute in minecraft:" + dimension + " run tp @p " + (place.getX() + 0.5) + " " + place.getY() + " " + (place.getZ() + 0.5));
		context.waitFor(client -> client.level != null && client.level.dimension().identifier().getPath().equals(dimension) && client.player != null
				&& client.gui.screen() == null, 1200);
		context.waitTicks(20);
	}

	private static void water(final ClientGameTestContext context, final TestServerContext server) {
		teleport(context, server, Vec3.atBottomCenterOf(TANK), 0.0F);
		waitForServer(context, server, 5);
		String current = "air -8.0";
		waterFog(context, "nothing", "0.10 thick, distance none, clouds colored", current);
		compare(context, Features.WATER_FOG, "whether the color under water is 1.8.9's", () -> String.valueOf(color(context).equals("0.02 0.02 0.20")), "true",
				"false");
		waterPicture(context, "without anything", density -> Math.exp(-0.1 * density));
		equip(context, server, "turtle_helmet[enchantments={respiration:1}]");
		waterFog(context, "Respiration", "0.07 thick, distance none, clouds colored", current);
		waterPicture(context, "with Respiration", distance -> Math.exp(-0.07 * distance));
		waterColor(context, "Respiration", "0.22 0.22 0.40");
		equip(context, server, "turtle_helmet[enchantments={respiration:3}]");
		waterFog(context, "Respiration III", "0.01 thick, distance none, clouds colored", current);
		waterColor(context, "Respiration III", "0.62 0.62 0.80");
		effect(context, server, "water_breathing");
		waterFog(context, "Water Breathing and Respiration III", "0.01 thick, distance none, clouds colored", current);
		waterColor(context, "Water Breathing and Respiration III", "0.80 0.80 0.98");
		equip(context, server, "air");
		waterFog(context, "Water Breathing", "0.01 thick, distance none, clouds colored", current);
		waterColor(context, "Water Breathing", "0.62 0.62 0.80");
		setVersion(context, Features.WATER_FOG, GameVersion.V1_7_10);
		String oldest = describeWater(context) + ", " + color(context);
		check(oldest.equals("0.05 thick, distance none, clouds colored, 0.02 0.02 0.20"), "in 1.7.10, Water Breathing should help less, but the fog was " + oldest);
		clearEffects(context, server);
		effect(context, server, "night_vision");
		// It brightens the color until its brightest part is 1.
		waterColor(context, "Night Vision", "0.10 0.10 1.00");
		clearEffects(context, server);
		setVersion(context, Features.WATER_FOG, GameVersion.CURRENT);
	}

	/** The end of the current release's fog moves while the eyes get used to the water, so only the start counts. */
	private static void waterFog(final ClientGameTestContext context, final String with, final String older, final String current) {
		compare(context, Features.WATER_FOG, "the fog under water with " + with, () -> describeWater(context), older, current);
	}

	private static String describeWater(final ClientGameTestContext context) {
		FogData fog = fog(context);
		return fog.environmentalEnd < 0.0F ? end(fog.environmentalEnd) + ", distance " + range(fog.renderDistanceStart, fog.renderDistanceEnd) + ", clouds "
				+ end(fog.cloudEnd) : String.format("air %.1f", fog.environmentalStart);
	}

	private static void waterColor(final ClientGameTestContext context, final String with, final String older) {
		setVersion(context, Features.WATER_FOG, GameVersion.V1_8_9);
		String color = color(context);
		LOGGER.info("The color under water with {} is {} in 1.8.9", with, color);
		check(color.equals(older), "the color under water with " + with + " should be " + older + " in 1.8.9, was " + color);
	}

	private static void lava(final ClientGameTestContext context, final TestServerContext server) {
		teleport(context, server, Vec3.atBottomCenterOf(LAVA), 0.0F);
		waitForServer(context, server, 5);
		lavaFog(context, "nothing", "0.3 to 1.0");
		effect(context, server, "fire_resistance");
		lavaFog(context, "Fire Resistance", "0.0 to 5.0");
		clearEffects(context, server);
		server.runCommand("gamemode spectator @p");
		waitForServer(context, server, 2);
		lavaFog(context, "the eyes of a spectator", "-8.0 to 64.0");
		server.runCommand("gamemode creative @p");
		effect(context, server, "blindness");
		context.waitTicks(30);
		compare(context, Features.LAVA_FOG, "the fog in lava with Blindness", () -> describe(context), "air 1.3 to 5.0, distance none, sky 4.0, clouds 4.0",
				"air 0.3 to 1.0, distance 115.2 to 128.0, sky 1.0, clouds 1.0");
		compare(context, Features.LAVA_FOG, "the color in lava with Blindness", () -> color(context), "0.00 0.00 0.00", "0.60 0.10 0.00");
		clearEffects(context, server);
	}

	private static void lavaFog(final ClientGameTestContext context, final String with, final String current) {
		compare(context, Features.LAVA_FOG, "the fog in lava with " + with, () -> {
			FogData fog = fog(context);
			return range(fog.environmentalStart, fog.environmentalEnd) + ", " + color(context) + ", distance " + range(fog.renderDistanceStart, fog.renderDistanceEnd);
		}, "2.00 thick, 0.60 0.10 0.00, distance none", current + ", 0.60 0.10 0.00, distance 115.2 to 128.0");
	}

	/** How much of the color of the fog is left in the dark. */
	private static void dark(final ClientGameTestContext context, final TestServerContext server) {
		teleport(context, server, Vec3.atBottomCenterOf(PLACE), 0.0F);
		waitForServer(context, server, 5);
		float outside = fog(context).color.x;
		compare(context, Features.DARK_FOG, "the color of the fog outside", () -> brightness(context, outside), "1.000", "1.000");
		teleport(context, server, Vec3.atBottomCenterOf(CAVE), 0.0F);
		waitForServer(context, server, 5);
		compare(context, Features.DARK_FOG, "the color of the fog in the dark", () -> brightness(context, outside), "0.250", "1.000");
		setVersion(context, Features.DARK_FOG, GameVersion.V1_7_10);
		String oldest = brightness(context, outside);
		check(oldest.equals("0.500"), "in 1.7.10, the fog should keep a half of its color in the dark, not " + oldest);
		fill(server, CAVE, CAVE, "light[level=7]");
		waitForServer(context, server, 5);
		// A light of 7 is as bright as 0.1795, and a quarter always stays.
		compare(context, Features.DARK_FOG, "the color of the fog with a light of 7", () -> brightness(context, outside), "0.385", "1.000");
		fill(server, CAVE, CAVE, "air");
		setDistance(context, 2);
		// 1/16 of the color with 1.8.9. In both versions, a shorter view distance also mixes in more of the darker color of the sky.
		compare(context, Features.DARK_FOG, "the color of the fog in the dark with a view distance of 2 chunks", () -> brightness(context, outside), "0.061", "0.970");
		setVersion(context, Features.DARK_FOG, GameVersion.V1_8_9);
		context.waitTicks(SETTLED_TICKS);
		teleport(context, server, Vec3.atBottomCenterOf(PLACE), 0.0F);
		waitForServer(context, server, 3);
		float soon = fog(context).color.x / outside;
		check(soon > 0.1F && soon < 0.8F, "the fog should get brighter slowly outside, but was " + soon + " after a few ticks");
		setVersion(context, Features.DARK_FOG, GameVersion.CURRENT);
		setDistance(context, 8);
	}

	private static String brightness(final ClientGameTestContext context, final float outside) {
		context.waitTicks(SETTLED_TICKS);
		return String.format("%.3f", fog(context).color.x / outside);
	}

	private static void equip(final ClientGameTestContext context, final TestServerContext server, final String helmet) {
		server.runCommand("item replace entity @p armor.head with " + helmet);
		waitForServer(context, server, 2);
	}

	private static void effect(final ClientGameTestContext context, final TestServerContext server, final String effect) {
		server.runCommand("effect give @p " + effect + " " + EFFECT_SECONDS);
		waitForServer(context, server, 2);
	}

	private static void clearEffects(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("effect clear @p");
		waitForServer(context, server, 2);
	}

	// Pictures

	/** How much of what is far away is seen, in shares of what is near. */
	private static void pictures(final ClientGameTestContext context) {
		setDistance(context, 2);
		context.waitTicks(20);
		setVersion(context, Features.DISTANCE_FOG, GameVersion.V1_8_9);
		checkPicture(context, "1.8.9's distance", PLACE, FAR_IN_AIR, distance -> 1.0 - Math.max(0.0, (distance - 24.0) / 8.0));
		setVersion(context, Features.DISTANCE_FOG, GameVersion.CURRENT);
		checkPicture(context, "the current release's distance", PLACE, FAR_IN_AIR, distance -> 1.0 - Math.max(distance / 1024.0, (distance - 28.0) / 4.0));
		setDistance(context, 8);
	}

	private static void waterPicture(final ClientGameTestContext context, final String with, final DoubleUnaryOperator seen) {
		setVersion(context, Features.WATER_FOG, GameVersion.V1_8_9);
		checkPicture(context, "1.8.9's water " + with, TANK, FAR_IN_WATER, seen);
		setVersion(context, Features.WATER_FOG, GameVersion.CURRENT);
	}

	/** The fog takes the same share of the difference between white and black as of any color. */
	private static void checkPicture(final ClientGameTestContext context, final String what, final BlockPos place, final int far, final DoubleUnaryOperator seen) {
		context.waitTicks(3);
		Vec3 eyes = context.computeOnClient(client -> client.gameRenderer.mainCamera().position());
		Vec3[] points = {center(place, 4, NEAR), center(place, 2, NEAR), center(place, -3, far), center(place, -5, far)};
		int[][] pixels = context.computeOnClient(client -> {
			int[][] found = new int[points.length][];
			for (int i = 0; i < found.length; i++) {
				found[i] = VisualScenarios.pixel(client, points[i]);
			}
			return found;
		});
		Path path = context.takeScreenshot("version-fog-" + what.replaceAll("[^a-z0-9]+", "-"));
		try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
			double near = brightness(image, pixels[0]) - brightness(image, pixels[1]);
			double farther = brightness(image, pixels[2]) - brightness(image, pixels[3]);
			double expected = (seen.applyAsDouble(points[2].distanceTo(eyes)) + seen.applyAsDouble(points[3].distanceTo(eyes)))
					/ (seen.applyAsDouble(points[0].distanceTo(eyes)) + seen.applyAsDouble(points[1].distanceTo(eyes)));
			LOGGER.info("With {}, white and black differ by {} near and {} far away, a share of {}, expected {}", what, near, farther, farther / near, expected);
			check(near > 0.1 && Math.abs(farther / near - expected) < PRECISION, "with " + what + ", a share of " + expected + " should be seen far away, was "
					+ farther / near);
		} catch (IOException e) {
			throw new AssertionError("could not read the screenshot " + path, e);
		}
	}

	private static Vec3 center(final BlockPos place, final int x, final int z) {
		return new Vec3(place.getX() + x + 1.0, place.getY() + 2.0, place.getZ() + z);
	}

	private static double brightness(final NativeImage image, final int[] middle) {
		double sum = 0.0;
		for (int x = -PATCH; x <= PATCH; x++) {
			for (int y = -PATCH; y <= PATCH; y++) {
				int pixel = image.getPixel(middle[0] + x, middle[1] + y);
				sum += ARGB.redFloat(pixel) + ARGB.greenFloat(pixel) + ARGB.blueFloat(pixel);
			}
		}
		int count = (2 * PATCH + 1) * (2 * PATCH + 1);
		return sum / count / 3.0;
	}
}
