package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.teleport;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.ClientLevelDataAccessor;
import com.urntt.version.gametest.mixin.GameRendererAccessor;
import com.urntt.version.gametest.mixin.LightmapRenderStateExtractorAccessor;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.joml.Vector4f;

/** The colors that light has, how high the clouds are, and the sky below the horizon. */
public final class VersionSkyGameTest implements FabricClientGameTest {
	/** Made from 1.8.9's code by a separate program: a situation in each line, and the 256 colors in it. */
	private static final String LIGHTMAPS = "/version-gametest/older_lightmap.txt";
	private static final int LIGHTS = 256;
	private static final int COLORS = 3;
	private static final int COLOR_DIGITS = 6;
	private static final int BYTE = 0xFF;
	private static final int SITUATIONS = 17;
	private static final int NETHER = -1;
	private static final int END = 1;

	private static final double X = 8.5;
	private static final double Z = 8.5;
	private static final double EYES = 1.62;
	private static final double SEA_LEVEL = 63.0;
	private static final double BOTTOM = -64.0;
	private static final double VIEW_DISTANCE = 128.0;
	private static final double FAR = 100.0;
	private static final double FIELD_OF_VIEW = 70.0;
	private static final int[] ANGLES = {8, 5, 3, -3, -5, -8, -12, -16, -20, -25, -30, -35};
	private static final double DEEPEST_CURRENT = -8.0;
	/** Of 255. */
	private static final double PRECISION = 2.5;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule advance_weather false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("time set noon");
			context.runOnClient(client -> {
				client.options.renderDistance().set(8);
				// Flying would show more.
				client.options.fovEffectScale().set(0.0);
			});
			compare(context, Features.CLOUD_HEIGHT, "the height of the clouds", () -> {
				context.waitTicks(2);
				float height = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.cloudHeight);
				return String.format("%.2f", height);
			}, "128.33", "192.33");
			skyBelow(context, server);
			light(context, server);
		}
		context.restoreDefaultGameOptions();
		TestSupport.resetConfig(context);
	}

	// Colors of Light

	private static void light(final ClientGameTestContext context, final TestServerContext server) {
		int differing = 0;
		int situations = 0;
		int dimension = 0;
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(VersionSkyGameTest.class.getResourceAsStream(LIGHTMAPS), StandardCharsets.UTF_8))) {
			for (String line : (Iterable<String>) lines.lines()::iterator) {
				String[] parts = line.split(" ");
				int next = Integer.parseInt(parts[9]);
				if (next != dimension) {
					VersionFogGameTest.travel(context, server, next == NETHER ? "the_nether" : "the_end", new BlockPos(8, 100, 8));
					dimension = next;
				}
				server.runCommand("time set " + parts[1]);
				waitForServer(context, server, 2);
				setVersion(context, Features.LIGHTMAP, GameVersion.CURRENT);
				int[] current = colors(context, parts);
				setVersion(context, Features.LIGHTMAP, GameVersion.V1_8_9);
				int[] older = colors(context, parts);
				int worst = 0;
				for (int i = 0; i < LIGHTS; i++) {
					int expected = Integer.parseInt(parts[parts.length - 1].substring(i * COLOR_DIGITS, (i + 1) * COLOR_DIGITS), 16);
					int off = difference(expected, older[i]);
					worst = Math.max(worst, off);
					check(off <= 1, String.format("in 1.8.9, %s, the light %d of blocks and %d of the sky should be %06x, was %06x", parts[0], i % 16, i / 16,
							expected, older[i] & 0xFFFFFF));
				}
				situations++;
				differing += Arrays.equals(current, older) ? 0 : 1;
				LOGGER.info("The colors of light in the situation {} differ by {} of 255 at most from 1.8.9's; no light is {} there and {} now", parts[0], worst,
						Integer.toHexString(older[0]), Integer.toHexString(current[0]));
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		check(situations == SITUATIONS && differing == SITUATIONS, "the colors should differ in all situations, but do in " + differing + " of " + situations);
		setVersion(context, Features.LIGHTMAP, GameVersion.CURRENT);
	}

	/**
	 * What the graphics card has after a frame in the situation.
	 *
	 * @param parts its name, time, rain, thunder, whether there is lightning, ticks of Night Vision, how near a boss is, brightness, flicker, dimension
	 */
	private static int[] colors(final ClientGameTestContext context, final String[] parts) {
		AtomicReference<int[]> read = new AtomicReference<>();
		context.runOnClient(client -> {
			client.level.setRainLevel(Float.parseFloat(parts[2]));
			client.level.setThunderLevel(Float.parseFloat(parts[3]));
			client.level.setSkyFlashTime(2 * Integer.parseInt(parts[4]));
			client.player.removeEffect(MobEffects.NIGHT_VISION);
			int nightVision = Integer.parseInt(parts[5]);
			if (nightVision > 0) {
				client.player.forceAddEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, nightVision), null);
			}
			GameRenderer renderer = client.gameRenderer;
			GameRendererAccessor accessor = (GameRendererAccessor) renderer;
			accessor.versionTest$setBossDarkening(Float.parseFloat(parts[6]));
			accessor.versionTest$setPreviousBossDarkening(Float.parseFloat(parts[6]));
			client.options.gamma().set(Double.parseDouble(parts[7]));
			LightmapRenderStateExtractorAccessor extractor = (LightmapRenderStateExtractorAccessor) accessor.versionTest$getLightmapRenderStateExtractor();
			extractor.versionTest$setFlicker(Float.parseFloat(parts[8]));
			extractor.versionTest$setNeedsUpdate(true);
			accessor.versionTest$getLightmapRenderStateExtractor().extract(renderer.gameRenderState().lightmapRenderState, 1.0F);
			accessor.versionTest$getLightmap().render(renderer.gameRenderState().lightmapRenderState);
			read(renderer.lightmap().texture(), read);
			client.player.removeEffect(MobEffects.NIGHT_VISION);
			client.level.setRainLevel(0.0F);
			client.level.setThunderLevel(0.0F);
			client.level.setSkyFlashTime(0);
			accessor.versionTest$setBossDarkening(0.0F);
			accessor.versionTest$setPreviousBossDarkening(0.0F);
		});
		context.waitFor(client -> read.get() != null);
		return read.get();
	}

	private static void read(final GpuTexture texture, final AtomicReference<int[]> colors) {
		int size = LIGHTS * texture.getFormat().blockSize();
		GpuBuffer buffer = RenderSystem.getDevice().createBuffer(() -> "Colors of light", GpuBuffer.USAGE_COPY_DST | GpuBuffer.USAGE_MAP_READ, size);
		RenderSystem.getDevice().createCommandEncoder().copyTextureToBuffer(texture, buffer, 0L, 0);
		RenderSystem.queueFencedTask(() -> {
			int[] found = new int[LIGHTS];
			try (GpuBufferSlice.MappedView view = buffer.map(true, false)) {
				ByteBuffer pixels = view.data();
				for (int i = 0; i < LIGHTS; i++) {
					found[i] = ARGB.color(BYTE, pixels.get(i * 4) & BYTE, pixels.get(i * 4 + 1) & BYTE, pixels.get(i * 4 + 2) & BYTE);
				}
			}
			buffer.close();
			colors.set(found);
		});
	}

	private static int difference(final int first, final int second) {
		return Math.max(Math.abs(ARGB.red(first) - ARGB.red(second)),
				Math.max(Math.abs(ARGB.green(first) - ARGB.green(second)), Math.abs(ARGB.blue(first) - ARGB.blue(second))));
	}

	// Sky below the Horizon

	private static void skyBelow(final ClientGameTestContext context, final TestServerContext server) {
		context.runOnClient(client -> {
			client.options.cloudStatus().set(CloudStatus.OFF);
			client.gui.hud.toggle();
		});
		server.runCommand("gamemode spectator @p");
		// Down there, nothing hides what is right below.
		fill(server, new BlockPos(5, -64, 5), new BlockPos(11, -50, 11), "air");
		setFlat(context, false);
		checkSky(context, server, "above the sea", 80.0, SEA_LEVEL);
		checkSky(context, server, "below the sea", 48.0, SEA_LEVEL);
		setFlat(context, true);
		checkSky(context, server, "in a flat world", 48.0, BOTTOM);
		server.runCommand("gamemode creative @p");
		context.runOnClient(client -> {
			client.gui.hud.toggle();
			client.options.cloudStatus().set(CloudStatus.FANCY);
		});
	}

	private static void setFlat(final ClientGameTestContext context, final boolean isFlat) {
		context.runOnClient(client -> ((ClientLevelDataAccessor) client.level.getLevelData()).versionTest$setFlat(isFlat));
	}

	/** @param horizon the height of 1.8.9's dark plane, under which it was black instead */
	private static void checkSky(final ClientGameTestContext context, final TestServerContext server, final String where, final double height,
			final double horizon) {
		teleport(context, server, new Vec3(X, height, Z), 0.0F);
		waitForServer(context, server, 2);
		double eyes = height + EYES;
		double[][] current = sky(context, GameVersion.CURRENT, where);
		double[][] older = sky(context, GameVersion.V1_8_9, where);
		Vector4f fog = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogData.color);
		Vector3fc top = context.computeOnClient(client -> client.gameRenderer.gameRenderState().levelRenderState.skyRenderState.skyColor);
		double[] fogColor = {fog.x * BYTE, fog.y * BYTE, fog.z * BYTE};
		double[] plane = {(top.x() * 0.2 + 0.04) * BYTE, (top.y() * 0.2 + 0.04) * BYTE, (top.z() * 0.6 + 0.1) * BYTE};
		double worst = 0.0;
		StringBuilder seen = new StringBuilder();
		for (int i = 0; i <= ANGLES.length; i++) {
			int angle = i == ANGLES.length ? -90 : ANGLES[i];
			if (angle > 0) {
				check(difference(current[i], older[i]) <= PRECISION, "the sky " + where + " at " + angle + " degrees should be the same in both versions, but is "
						+ Arrays.toString(older[i]) + " instead of " + Arrays.toString(current[i]));
				continue;
			}
			// The middle of the pixel is not exactly at the angle, which is seen close to the horizon.
			double sine = Math.sin(Math.toRadians(-older[i][COLORS]));
			double[] below = {0.0, 0.0, 0.0};
			double away;
			if (eyes < horizon) {
				// The small square right below is one block away, and the large one four.
				away = (angle == -90 ? 1.0 : 4.0) / sine;
			} else {
				below = plane;
				away = (eyes - horizon) / sine;
			}
			double part = Math.min(away / VIEW_DISTANCE, 1.0);
			double[] expected = new double[below.length];
			for (int color = 0; color < below.length; color++) {
				expected[color] = below[color] * (1.0 - part) + fogColor[color] * part;
			}
			worst = Math.max(worst, difference(expected, older[i]));
			seen.append(' ').append(angle).append(": ").append(Arrays.toString(older[i])).append(" / ").append(Arrays.toString(current[i]));
			check(difference(expected, older[i]) <= PRECISION, "in 1.8.9, the sky " + where + " at " + angle + " degrees should be " + Arrays.toString(expected)
					+ ", was " + Arrays.toString(older[i]));
			if (angle < DEEPEST_CURRENT) {
				check(difference(fogColor, current[i]) <= PRECISION, "the sky " + where + " at " + angle + " degrees should have the color of the fog, "
						+ Arrays.toString(fogColor) + ", was " + Arrays.toString(current[i]));
			}
		}
		LOGGER.info("The sky {} is off by {} of 255 at most in 1.8.9; it is there / now:{}", where, worst, seen);
	}

	/** The colors at each of the {@link #ANGLES}, and then of what is straight below, each with the exact angle. */
	private static double[][] sky(final ClientGameTestContext context, final GameVersion version, final String where) {
		setVersion(context, Features.SKY_BELOW, version);
		double[][] colors = Arrays.copyOf(picture(context, where + "-" + version.id(), 15.0F, ANGLES), ANGLES.length + 1);
		colors[ANGLES.length] = picture(context, where + "-straight-down-" + version.id(), 90.0F, new int[] {-90})[0];
		setVersion(context, Features.SKY_BELOW, GameVersion.CURRENT);
		return colors;
	}

	private static double[][] picture(final ClientGameTestContext context, final String name, final float pitch, final int[] angles) {
		context.runOnClient(client -> {
			client.player.setXRot(pitch);
			client.player.xRotO = pitch;
		});
		context.waitTicks(3);
		int[][] pixels = context.computeOnClient(client -> pixels(client, angles));
		Path path = context.takeScreenshot("version-sky-" + name.replaceAll("[^a-z0-9]+", "-"));
		try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
			double[][] colors = new double[angles.length][];
			for (int i = 0; i < angles.length; i++) {
				int color = image.getPixel(pixels[i][0], pixels[i][1]);
				double middle = 1.0 - 2.0 * (pixels[i][1] + 0.5) / image.getHeight();
				double angle = Math.toDegrees(Math.atan(middle * Math.tan(Math.toRadians(FIELD_OF_VIEW / 2.0)))) - pitch;
				check(Math.abs(angle - angles[i]) < 0.2, "a pixel should be at " + angles[i] + " degrees, but is at " + angle);
				colors[i] = new double[] {ARGB.red(color), ARGB.green(color), ARGB.blue(color), angle};
			}
			return colors;
		} catch (IOException e) {
			throw new AssertionError("could not read the screenshot " + path, e);
		}
	}

	private static int[][] pixels(final Minecraft client, final int[] angles) {
		Vec3 camera = client.gameRenderer.mainCamera().position();
		int[][] pixels = new int[angles.length][];
		for (int i = 0; i < angles.length; i++) {
			double angle = Math.toRadians(angles[i]);
			pixels[i] = VisualScenarios.pixel(client, camera.add(0.0, Math.sin(angle) * FAR, Math.cos(angle) * FAR));
			check(pixels[i][1] >= 0 && pixels[i][1] < client.getWindow().getHeight(), String.format(Locale.ROOT, "%d degrees should be in the picture", angles[i]));
		}
		return pixels;
	}

	private static double difference(final double[] first, final double[] second) {
		double most = 0.0;
		for (int i = 0; i < COLORS; i++) {
			most = Math.max(most, Math.abs(first[i] - second[i]));
		}
		return most;
	}
}
