package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Checks the enchantment glint, the tint of hurt mobs, and where a fishing line starts, in each of their versions. */
public final class VersionVisualsGameTest implements FabricClientGameTest {
	/** The blue part of the old glint's colour, which its brightness adds the square of, and how dim 1.7.10's was. */
	private static final double BLUE = 0xCC / 255.0;
	private static final double DIM = 0.76;
	/** How far the average brightness of a glint may be from the expected one, in parts of it. */
	private static final double BRIGHTNESS_TOLERANCE = 0.25;
	/** How well the stripes on the screen must fit those of the version, and at most those of the other one. */
	private static final double FIT = 0.97;
	private static final double NO_FIT = 0.8;
	private static final double TINT_TOLERANCE = 0.02;
	private static final double LINE_TOLERANCE = 1.0E-3;
	private static final int NARROW_VIEW = 60;
	private static final int WIDE_VIEW = 100;
	/** How far down vanilla moves the line's start for a sneaking player seen from outside, which 1.7.10 did not. */
	private static final double SNEAK_DROP = 0.1875;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("effect give @a minecraft:saturation infinite 0 true");
			BlockPos base = TestSupport.feet(context);

			VisualScenarios.Scene scene = VisualScenarios.summonScene(context, server, base);
			try {
				checkGlint(context, scene);
				checkHurtTint(context, scene);
			} finally {
				VisualScenarios.removeScene(context, server);
			}
			checkRodLine(context, server, base);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkGlint(final ClientGameTestContext context, final VisualScenarios.Scene scene) {
		double[] stripes = VisualScenarios.stripes(context);
		double mean = 0.0;
		double meanSquare = 0.0;
		for (double stripe : stripes) {
			mean += stripe / stripes.length;
			meanSquare += stripe * stripe / stripes.length;
		}
		VisualScenarios.Glint plain = VisualScenarios.withoutGlint(context, scene);
		Shine current = shine(context, scene, plain, stripes, GameVersion.CURRENT);
		Shine old = shine(context, scene, plain, stripes, GameVersion.V1_8_9);
		Shine older = shine(context, scene, plain, stripes, GameVersion.V1_7_10);
		LOGGER.info("What the glint adds to the blue of a black block, of one in the hotbar, and of black armor, and how well "
				+ "its stripes fit those of 1.8.9 and 1.7.10; current: {}; 1.8.9: {}; 1.7.10: {}", current, old, older);

		// Two layers, each adding the square of its colour, except in 1.7.10's screens, which added the colour itself.
		double bright = 2.0 * meanSquare * BLUE * BLUE;
		double dim = bright * DIM * DIM;
		checkBrightness(old.block(), bright, "1.8.9's glint on a block");
		checkBrightness(old.slot(), bright, "1.8.9's glint in the hotbar");
		checkBrightness(old.armor(), dim, "1.8.9's glint on armor");
		checkBrightness(older.block(), dim, "1.7.10's glint on a block");
		checkBrightness(older.slot(), 2.0 * mean * BLUE, "1.7.10's glint in the hotbar");
		checkBrightness(older.armor(), dim, "1.7.10's glint on armor");
		check(current.block() < bright / 1.5 && current.armor() < dim / 2.0, "the current glint should be dimmer than 1.8.9's, "
				+ "but is " + current);
		check(old.fit1_8_9() > FIT && old.fit1_7_10() < NO_FIT, "1.8.9's stripes should be where that version drew them, but "
				+ old);
		check(older.fit1_7_10() > FIT && older.fit1_8_9() < NO_FIT, "1.7.10's stripes should be where that version drew them, "
				+ "but " + older);
		check(current.fit1_8_9() < NO_FIT && current.fit1_7_10() < NO_FIT, "the current pattern should not be an old one, but "
				+ current);
	}

	private static void checkBrightness(final double actual, final double expected, final String what) {
		check(Math.abs(actual - expected) < BRIGHTNESS_TOLERANCE * expected, what + " should add " + expected
				+ " to a black pixel's blue on average, but added " + actual);
	}

	/**
	 * The average blue a glint adds over {@link VisualScenarios#MOMENTS}, and how the stripes on the block fit the places
	 * each old version drew them at, as a correlation.
	 */
	private record Shine(double block, double slot, double armor, double fit1_8_9, double fit1_7_10) {
	}

	private static Shine shine(final ClientGameTestContext context, final VisualScenarios.Scene scene,
			final VisualScenarios.Glint plain, final double[] stripes, final GameVersion version) {
		setVersion(context, Features.GLINT, version);
		double[] sums = new double[3];
		int moments = VisualScenarios.MOMENTS.length;
		int points = plain.face().length;
		double[] seen = new double[moments * points];
		double[] expected1_8_9 = new double[seen.length];
		double[] expected1_7_10 = new double[seen.length];
		for (int moment = 0; moment < moments; moment++) {
			VisualScenarios.Glint glint = VisualScenarios.glintAt(context, scene, VisualScenarios.MOMENTS[moment], "version-glint-"
					+ version.id() + "-" + moment).minus(plain);
			long millis = VisualScenarios.MOMENTS[moment];
			sums[0] += glint.average() / moments;
			sums[1] += glint.slot() / moments;
			sums[2] += glint.armor() / moments;
			for (int point = 0; point < points; point++) {
				double u = VisualScenarios.faceU(point);
				double v = VisualScenarios.faceV(point);
				int index = moment * points + point;
				seen[index] = glint.face()[point];
				expected1_8_9[index] = layers(stripes, millis, u / 4.0, v / 4.0);
				expected1_7_10[index] = layers(stripes, millis, (1.0 - u) / 8.0, v / 8.0);
			}
		}
		setVersion(context, Features.GLINT, GameVersion.CURRENT);
		return new Shine(sums[0], sums[1], sums[2], correlation(seen, expected1_8_9), correlation(seen, expected1_7_10));
	}

	/**
	 * What both layers of an old version's glint add at a point of the stripes' texture: turned by -50 degrees and moving
	 * by a texture in 3 seconds, and by 10 degrees and moving the other way in 4.873 seconds.
	 */
	private static double layers(final double[] stripes, final double millis, final double u, final double v) {
		double first = stripe(stripes, turned(u, v, -50.0) + millis / 3000.0);
		double second = stripe(stripes, turned(u, v, 10.0) - millis / 4873.0);
		return first * first + second * second;
	}

	private static double turned(final double u, final double v, final double degrees) {
		return u * Math.cos(Math.toRadians(degrees)) - v * Math.sin(Math.toRadians(degrees));
	}

	/** The stripes at {@code u}, blended between their columns' middles as the texture is. */
	private static double stripe(final double[] stripes, final double u) {
		double column = (u - Math.floor(u)) * stripes.length - 0.5;
		int left = (int) Math.floor(column);
		double part = column - left;
		return stripes[Math.floorMod(left, stripes.length)] * (1.0 - part) + stripes[Math.floorMod(left + 1, stripes.length)] * part;
	}

	private static double correlation(final double[] first, final double[] second) {
		double firstMean = 0.0;
		double secondMean = 0.0;
		for (int index = 0; index < first.length; index++) {
			firstMean += first[index] / first.length;
			secondMean += second[index] / first.length;
		}
		double both = 0.0;
		double firstSquares = 0.0;
		double secondSquares = 0.0;
		for (int index = 0; index < first.length; index++) {
			both += (first[index] - firstMean) * (second[index] - secondMean);
			firstSquares += (first[index] - firstMean) * (first[index] - firstMean);
			secondSquares += (second[index] - secondMean) * (second[index] - secondMean);
		}
		return both / Math.sqrt(firstSquares * secondSquares);
	}

	private static void checkHurtTint(final ClientGameTestContext context, final VisualScenarios.Scene scene) {
		VisualScenarios.Tint current = VisualScenarios.hurtTint(context, scene, "version-hurt-current");
		setVersion(context, Features.HURT_TINT, GameVersion.V1_7_10);
		VisualScenarios.Tint old = VisualScenarios.hurtTint(context, scene, "version-hurt-1.7.10");
		setVersion(context, Features.HURT_TINT, GameVersion.CURRENT);
		LOGGER.info("The green and red a pig keeps while it is hurt, current and 1.7.10: {} and {}", current, old);
		check(Math.abs(current.green() - 0.7) < TINT_TOLERANCE, "a hurt pig should now keep 70% of its green, but keeps "
				+ current.green());
		check(Math.abs(old.green() - 0.6) < TINT_TOLERANCE, "1.7.10's hurt pig should keep 60% of its green, but keeps "
				+ old.green());
		check(old.red() > current.red(), "1.7.10's hurt pig should be redder than now, but " + old + " is not over " + current);
	}

	private static void checkRodLine(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		VisualScenarios.castRod(context, server, base);
		List<GameVersion> versions = List.of(GameVersion.CURRENT, GameVersion.V1_8_9, GameVersion.V1_7_10);
		Vec3[][] starts = new Vec3[versions.size()][];
		for (GameVersion version : versions) {
			setVersion(context, Features.ROD_LINE, version);
			Vec3 narrow = VisualScenarios.lineStart(context, CameraType.FIRST_PERSON, NARROW_VIEW);
			Vec3 wide = VisualScenarios.lineStart(context, CameraType.FIRST_PERSON, WIDE_VIEW);
			Vec3 outside = VisualScenarios.lineStart(context, CameraType.THIRD_PERSON_BACK, NARROW_VIEW);
			context.getInput().holdKey(options -> options.keyShift);
			context.waitFor(client -> client.player.isCrouching());
			Vec3 sneaking = VisualScenarios.lineStart(context, CameraType.THIRD_PERSON_BACK, NARROW_VIEW);
			context.getInput().releaseKey(options -> options.keyShift);
			context.waitFor(client -> !client.player.isCrouching());
			LOGGER.info("Where a fishing line starts from the eyes, to the right, up, and ahead, with {}, at a field of view of {} "
					+ "and {}, from outside, and from outside while sneaking: {}, {}, {}, {}", version.displayName(), NARROW_VIEW,
					WIDE_VIEW, narrow, wide, outside, sneaking);
			starts[versions.indexOf(version)] = new Vec3[] {narrow, wide, outside, sneaking};
		}
		setVersion(context, Features.ROD_LINE, GameVersion.CURRENT);
		VisualScenarios.reelIn(context, server);

		Vec3[] current = starts[0];
		check(current[0].distanceTo(current[1]) > 0.05, "the current line's start should move with the field of view, but it is "
				+ current[0] + " and " + current[1]);
		checkStart(current[2], new Vec3(0.35, -0.45, 0.8), "the current line seen from outside");
		checkStart(current[3], new Vec3(0.35, -0.45 - SNEAK_DROP, 0.8), "the current line of a sneaking player");
		for (int view = 0; view < 2; view++) {
			checkStart(starts[1][view], new Vec3(0.36, 0.03, 0.35), "1.8.9's line in first person");
			checkStart(starts[2][view], new Vec3(0.5, 0.03, 0.8), "1.7.10's line in first person");
		}
		checkStart(starts[1][2], current[2], "1.8.9's line seen from outside");
		checkStart(starts[1][3], current[3], "1.8.9's line of a sneaking player");
		checkStart(starts[2][2], new Vec3(0.35, -0.45, 0.85), "1.7.10's line seen from outside");
		checkStart(starts[2][3], new Vec3(0.35, -0.45, 0.85), "1.7.10's line of a sneaking player");
	}

	private static void checkStart(final Vec3 actual, final Vec3 expected, final String what) {
		check(actual.distanceTo(expected) < LINE_TOLERANCE, what + " should start at " + expected + " from the eyes, but starts at "
				+ actual);
	}
}
