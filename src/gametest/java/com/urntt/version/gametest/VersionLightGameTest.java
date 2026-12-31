package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.light.WaterLight;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the light in water and ice, in both versions, on the integrated server and on the client: in blocks that are
 * placed, in chunks that are there while the version changes, in saved ones, and in new ones.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionLightGameTest implements FabricClientGameTest {
	private static final int DEPTH = 10;
	private static final int RELIGHT_TICKS = 100;
	private static final int MOST_TICKS = 1200;
	static final String OLDER = "12 9 0, 12";
	static final String CURRENT = "14 13 10, 14";
	/** Farther away than any chunk that is loaded. */
	private static final int FAR = 2000;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		TestWorldSave save;
		BlockPos place;
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			save = singleplayer.getWorldSave();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamerule random_tick_speed 0");
			place = place(TestSupport.feet(context));
			TestSupport.teleport(context, server, Vec3.atBottomCenterOf(place.offset(-6, 0, -6)), 0.0F);
			build(server, place);
			waitForServer(context, server, 20);
			measure(context, server, place, "in water that was placed", CURRENT);
			checkRemoval(context, server, place, 13);

			setVersion(context, Features.WATER_LIGHT, GameVersion.V1_8_9);
			waitForServer(context, server, RELIGHT_TICKS);
			measure(context, server, place, "after the change to 1.8.9", OLDER);
			checkConsistency(context, server, place);
			checkRemoval(context, server, place, 9);
			setVersion(context, Features.WATER_LIGHT, GameVersion.CURRENT);
			compare(context, Features.WATER_LIGHT, "whether ice melts next to a light of 11, and of 12, and frosted ice", () -> {
				waitForVersion(context, server);
				return melt(context, server, place.offset(6, 0, 6));
			},
					"false true, false true", "false true, false true");
			compare(context, Features.WATER_LIGHT, "whether a new chunk has the light of 1.8.9", () -> {
				waitForVersion(context, server);
				return server.computeOnServer(minecraft -> {
					int chunk = WaterLight.isOlder(minecraft.overworld()) ? FAR : -FAR;
					return String.valueOf(WaterLight.hasOlderLight(minecraft.overworld().getChunk(chunk, chunk)));
				});
			}, "true", "false");
			setVersion(context, Features.WATER_LIGHT, GameVersion.V1_8_9);
			waitForServer(context, server, RELIGHT_TICKS);
			measure(context, server, place, "after the second change to 1.8.9", OLDER);
			checkQuickChanges(context, server, place);
		}
		try (TestSingleplayerContext singleplayer = save.open()) {
			TestServerContext server = singleplayer.getServer();
			check(server.computeOnServer(minecraft -> WaterLight.hasOlderLight(minecraft.overworld().getChunkAt(place))), "the chunk should know its light after a "
					+ "restart");
			singleplayer.getConnection().waitForChunksRender();
			measure(context, server, place, "after a restart with 1.8.9", OLDER);
		}
		// The version changes while the world is not open.
		setVersion(context, Features.WATER_LIGHT, GameVersion.CURRENT);
		try (TestSingleplayerContext singleplayer = save.open()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			waitForServer(context, server, RELIGHT_TICKS);
			measure(context, server, place, "after a restart with the current release", CURRENT);
			checkConsistency(context, server, place);
			check(!server.computeOnServer(minecraft -> WaterLight.hasOlderLight(minecraft.overworld().getChunkAt(place))), "the chunk should know its new light");
		}
		TestSupport.resetConfig(context);
	}

	/** Whatever the light engine is doing when the version changes, no light of the other one should be left. */
	private static void checkQuickChanges(final ClientGameTestContext context, final TestServerContext server, final BlockPos place) {
		for (int ticks : new int[] {1, 2, 3, 5, 8, 13, 21, 34}) {
			setVersion(context, Features.WATER_LIGHT, GameVersion.CURRENT);
			waitForServer(context, server, ticks);
			setVersion(context, Features.WATER_LIGHT, GameVersion.V1_8_9);
			waitForServer(context, server, ticks);
		}
		waitForServer(context, server, RELIGHT_TICKS);
		measure(context, server, place, "after many quick changes", OLDER);
		checkConsistency(context, server, place);
	}

	/** Waits until the light engine works with the version that was chosen. */
	private static void waitForVersion(final ClientGameTestContext context, final TestServerContext server) {
		for (int i = 0; i < RELIGHT_TICKS && !server.computeOnServer(minecraft -> WaterLight.isOlder(minecraft.overworld())
				== WaterLight.shouldBeOlder(minecraft.overworld())); i++) {
			waitForServer(context, server, 1);
		}
	}

	/** The corner of four chunks near {@code feet}, at its height. */
	static BlockPos place(final BlockPos feet) {
		return new BlockPos((feet.getX() >> 4) + 1 << 4, feet.getY(), (feet.getZ() >> 4) + 1 << 4);
	}

	/** Builds a tank of water below the sky, and a tunnel with a glowstone behind ice next to it. */
	static void build(final TestServerContext server, final BlockPos place) {
		fill(server, place.offset(-3, 0, -3), place.offset(2, DEPTH - 1, 2), "minecraft:stone");
		fill(server, place.offset(-2, 0, -2), place.offset(1, DEPTH - 1, 1), "minecraft:water");
		BlockPos ice = ice(place);
		fill(server, ice.offset(-2, -1, -1), ice.offset(3, 1, 1), "minecraft:stone");
		fill(server, ice.west(), ice.west(), "minecraft:glowstone");
		fill(server, ice, ice, "minecraft:ice");
		fill(server, ice.east(), ice.east(), "minecraft:air");
	}

	private static BlockPos ice(final BlockPos place) {
		return place.offset(9, 1, -8);
	}

	/** Waits until the light is right, which takes a busy computer longer. */
	private static void measure(final ClientGameTestContext context, final TestServerContext server, final BlockPos place, final String when, final String expected) {
		int ticks = 0;
		String onServer;
		String onClient;
		do {
			onServer = server.computeOnServer(minecraft -> light(minecraft.overworld(), place));
			onClient = context.computeOnClient(client -> light(client.level, place));
			if (onServer.equals(expected) && onClient.equals(expected)) {
				break;
			}
			waitForServer(context, server, 10);
			ticks += 10;
		} while (ticks < MOST_TICKS);
		LOGGER.info("The light 1, 2, and 5 blocks below the water, and in ice, {}: {} on the server and {} on the client after {} more ticks", when, onServer, onClient,
				ticks);
		check(onServer.equals(expected), "the light on the server " + when + " should be " + expected + ", but is " + onServer);
		check(onClient.equals(expected), "the light on the client " + when + " should be " + expected + ", but is " + onClient);
	}

	static String light(final Level level, final BlockPos place) {
		return Stream.of(1, 2, 5).map(depth -> String.valueOf(level.getBrightness(LightLayer.SKY, place.above(DEPTH - depth)))).collect(Collectors.joining(" "))
				+ ", " + level.getBrightness(LightLayer.BLOCK, ice(place));
	}

	/** No light around the tank should be left that the game would work out differently. */
	private static void checkConsistency(final ClientGameTestContext context, final TestServerContext server, final BlockPos place) {
		List<Integer> before = server.computeOnServer(minecraft -> {
			List<Integer> levels = levels(minecraft.overworld(), place);
			around(place).forEach(pos -> minecraft.overworld().getLightEngine().checkBlock(pos));
			return levels;
		});
		waitForServer(context, server, 20);
		check(server.computeOnServer(minecraft -> levels(minecraft.overworld(), place)).equals(before), "the light should not change when the game looks again");
	}

	private static List<Integer> levels(final Level level, final BlockPos place) {
		return around(place).flatMap(pos -> Stream.of(level.getBrightness(LightLayer.SKY, pos), level.getBrightness(LightLayer.BLOCK, pos))).toList();
	}

	private static Stream<BlockPos> around(final BlockPos place) {
		return BlockPos.betweenClosedStream(place.offset(-6, 0, -10), place.offset(13, DEPTH + 2, 5)).map(BlockPos::immutable);
	}

	/** Light that goes out in water should not leave any behind. */
	private static void checkRemoval(final ClientGameTestContext context, final TestServerContext server, final BlockPos place, final int expected) {
		BlockPos lamp = place.above(4);
		fill(server, lamp, lamp, "minecraft:glowstone");
		waitForServer(context, server, 5);
		int light = server.computeOnServer(minecraft -> minecraft.overworld().getBrightness(LightLayer.BLOCK, lamp.above(2)));
		check(light == expected, "two blocks above a glowstone in the water, there should be a light of " + expected + ", but there is " + light);
		fill(server, lamp, lamp, "minecraft:water");
		waitForServer(context, server, 5);
		List<String> left = server.computeOnServer(minecraft -> BlockPos.betweenClosedStream(place.offset(-2, 0, -2), place.offset(1, DEPTH + 2, 1))
				.filter(pos -> minecraft.overworld().getBrightness(LightLayer.BLOCK, pos) > 0).map(BlockPos::toShortString).toList());
		check(left.isEmpty(), "without the glowstone, there should be no light, but there is at " + left);
	}

	/** Ice needs less light to melt the more it takes away itself, so it always melts next to the same light. */
	private static String melt(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos) {
		List<String> results = new ArrayList<>();
		for (String ice : new String[] {"minecraft:ice", "minecraft:frosted_ice"}) {
			List<String> melted = new ArrayList<>();
			for (int light : new int[] {11, 12}) {
				fill(server, pos.offset(-1, 0, -1), pos.offset(2, 2, 1), "minecraft:stone");
				fill(server, pos.above(), pos.above(), ice);
				fill(server, pos.above().east(), pos.above().east(), "minecraft:light[level=" + light + "]");
				waitForServer(context, server, 5);
				melted.add(server.computeOnServer(minecraft -> {
					ServerLevel level = minecraft.overworld();
					BlockState state = level.getBlockState(pos.above());
					if (state.is(Blocks.ICE)) {
						state.randomTick(level, pos.above(), level.getRandom());
					} else {
						// It only melts by itself if it is the third time or there is no other ice around.
						state.tick(level, pos.above(), level.getRandom());
					}
					return String.valueOf(!level.getBlockState(pos.above()).equals(state));
				}));
			}
			results.add(String.join(" ", melted));
		}
		fill(server, pos.offset(-1, 0, -1), pos.offset(2, 2, 1), "minecraft:air");
		return String.join(", ", results);
	}
}
