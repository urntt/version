package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Measures the animation features in a singleplayer world, each in all of its versions: the display transforms the
 * game resolves for held items in both hands, in first and in third person; how a drawn bow is stretched; where
 * mannequins' held items are drawn from, relative to their hands; the offset the player's own sneaking body is drawn at;
 * how the first-person item turns while the arm swings during its use; and whether the first-person hand dips when an
 * item is used. {@link VersionSwingGameTest} measures when the arm swings.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionAnimationGameTest implements FabricClientGameTest {
	/** How far a point placed by a display transform may be from the expected one, in blocks. */
	private static final double POINT_TOLERANCE = 1.0E-3;
	/** How far an offset in the arm's frame may be from the expected one, in blocks. */
	private static final double OFFSET_TOLERANCE = 1.0E-4;
	/** Where the current game draws a held item from, in the arm's frame at the hand. */
	private static final Vector3f HAND_TO_ITEM = new Vector3f(-1.0F / 16.0F, 10.0F / 16.0F, -2.0F / 16.0F);
	/** How far the current game moves a crouching humanoid's arms down, in blocks. */
	private static final float CROUCH_ARM_DROP = 3.2F / 16.0F;
	/** How far 1.8.9 moved a sneaking entity's held item along its arm. */
	private static final float SNEAK_ITEM_SLIDE = 0.203125F;
	/** How much further out 1.8.9 held an item in a slim right arm. */
	private static final float SLIM_ARM_OFFSET = 0.5F / 16.0F;
	/** How far a turn of the first-person item may be from the expected one, in radians. */
	private static final double TURN_TOLERANCE = 2.0E-3;
	/** Ticks of holding attack on dirt during the shield's use, a little less than it takes to break it. */
	private static final int SWING_TICKS = 10;
	/** How much longer a fully drawn bow is, and how far an entry of the stretched pose may be from the expected one. */
	private static final float BOW_STRETCH = 1.2F;
	private static final float STRETCH_TOLERANCE = 1.0E-4F;
	/** The drop vanilla draws a crouching player with. */
	private static final double CROUCH_DROP = 2.0 / 16.0;
	/** How far a crouching player's model moves down since 1.8, which 1.7.10 did not: 3.2/16 at a scale of 0.9375. */
	private static final double MODEL_DROP = 0.1875;
	/** How far a blocking arm is raised, and turned in since 1.8, in radians, and how far it sways while standing. */
	private static final double BLOCKING_RAISE = 0.9424779;
	private static final double BLOCKING_TURN = 0.5235988;
	private static final double ARM_TOLERANCE = 0.07;
	private static final float SWORD_TOLERANCE = 1.0E-4F;

	private static final ItemDisplayContext FIRST_RIGHT = ItemDisplayContext.FIRST_PERSON_RIGHT_HAND;
	private static final ItemDisplayContext FIRST_LEFT = ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
	private static final ItemDisplayContext THIRD_RIGHT = ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
	private static final ItemDisplayContext THIRD_LEFT = ItemDisplayContext.THIRD_PERSON_LEFT_HAND;

	/**
	 * The current game's transforms from its models, and 1.8.9's converted into the current frame. The conversions were
	 * checked against 1.8.9's own sequence of transforms, which they match to within 1.0E-6 blocks.
	 */
	private static final ItemTransform ROD_FIRST = AnimationScenarios.transform(0, 90, 25, 0, 1.6F, 0.8F, 0.68F);
	private static final ItemTransform ROD_FIRST_LEFT = AnimationScenarios.transform(0, -90, -25, 0, 1.6F, 0.8F, 0.68F);
	private static final ItemTransform ROD_FIRST_1_8_9 = AnimationScenarios.transform(25, 90, 0, 1.1314F, 3.2F, 1.1314F, 0.68F);
	private static final ItemTransform ROD_FIRST_LEFT_1_8_9 = AnimationScenarios.transform(25, -90, 0, 1.1314F, 3.2F, 1.1314F, 0.68F);
	private static final ItemTransform ROD_FIRST_1_7_10 = AnimationScenarios.transform(180, 85, -155, 0.1218F, 3.6615F, -2.0499F, 0.6F);
	private static final ItemTransform ROD_FIRST_LEFT_1_7_10 = AnimationScenarios.transform(0, -85, -25, 0.1218F, 3.6615F, -2.0499F, 0.6F);
	private static final ItemTransform THIN_FIRST = AnimationScenarios.transform(0, 45, 0, 0, 4.2F, 0, 0.4F);
	private static final ItemTransform THIN_FIRST_1_8_9 = AnimationScenarios.transform(0, 45, 0, 0, 4, 0, 0.4F);
	private static final ItemTransform GENERATED_FIRST = AnimationScenarios.transform(0, -90, 25, 1.13F, 3.2F, 1.13F, 0.68F);
	private static final ItemTransform HANDHELD_FIRST_LEFT = AnimationScenarios.transform(0, 90, -25, 1.13F, 3.2F, 1.13F, 0.68F);
	private static final ItemTransform FLAT_FIRST_1_7_10 = AnimationScenarios.transform(0, -85, 25, -0.1218F, 3.6615F, 2.0499F, 0.6F);
	private static final ItemTransform HANDHELD_FIRST_LEFT_1_7_10 = AnimationScenarios.transform(180, 85, 155, -0.1218F, 3.6615F, 2.0499F, 0.6F);
	private static final ItemTransform BLOCK_FIRST = AnimationScenarios.transform(0, 45, 0, 0, 0, 0, 0.4F);
	private static final ItemTransform BLOCK_FIRST_LEFT = AnimationScenarios.transform(0, 225, 0, 0, 0, 0, 0.4F);
	private static final ItemTransform FRONT_FIRST = AnimationScenarios.transform(0, 135, 0, 0, 0, 0, 0.4F);
	private static final ItemTransform CHEST_FIRST = AnimationScenarios.transform(0, 315, 0, 0, 0, 0, 0.4F);
	private static final ItemTransform GENERATED_THIRD = AnimationScenarios.transform(0, 0, 0, 0, 3, 1, 0.55F);
	private static final ItemTransform ROD_THIRD = AnimationScenarios.transform(0, 90, 55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_LEFT = AnimationScenarios.transform(0, -90, -55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_1_8_9 = AnimationScenarios.transform(55, 90, 0, 0, 4, 3, 0.85F);
	private static final ItemTransform ROD_THIRD_LEFT_1_8_9 = AnimationScenarios.transform(55, -90, 0, 0, 4, 3, 0.85F);
	private static final ItemTransform HANDHELD_THIRD = AnimationScenarios.transform(0, -90, 55, 0, 4, 0.5F, 0.85F);
	private static final ItemTransform BLOCK_THIRD = AnimationScenarios.transform(75, 45, 0, 0, 2.5F, 0, 0.375F);
	private static final ItemTransform THIN_THIRD = AnimationScenarios.transform(75, 45, 0, 0, 2.5F, 2, 0.375F);
	private static final ItemTransform CARPET_THIRD_1_8_9 = legacyBlockThird(0, 2.5F, 2.5F);
	private static final ItemTransform FLAT_THIRD_1_7_10 = AnimationScenarios.transform(15.4992F, -11.3468F, 14.9551F, -1.6296F, 2.7332F, 1.5492F, 0.5625F);

	private static final List<Case> CASES_1_8_9 = List.of(
			new Case("fishing_rod", FIRST_RIGHT, ROD_FIRST, ROD_FIRST_1_8_9),
			new Case("fishing_rod", FIRST_LEFT, ROD_FIRST_LEFT, ROD_FIRST_LEFT_1_8_9),
			new Case("oak_trapdoor", FIRST_RIGHT, THIN_FIRST, THIN_FIRST_1_8_9),
			new Case("daylight_detector", FIRST_RIGHT, THIN_FIRST, THIN_FIRST_1_8_9),
			new Case("stone_pressure_plate", FIRST_RIGHT, THIN_FIRST, AnimationScenarios.transform(0, 45, 0, 0, 3, 0, 0.4F)),
			new Case("white_carpet", FIRST_RIGHT, THIN_FIRST, THIN_FIRST),
			new Case("oak_fence_gate", FIRST_RIGHT, BLOCK_FIRST, FRONT_FIRST),
			new Case("oak_fence_gate", FIRST_LEFT, BLOCK_FIRST_LEFT, CHEST_FIRST),
			new Case("furnace", FIRST_RIGHT, FRONT_FIRST, BLOCK_FIRST),
			new Case("furnace", FIRST_LEFT, FRONT_FIRST, BLOCK_FIRST),
			new Case("carved_pumpkin", FIRST_RIGHT, FRONT_FIRST, BLOCK_FIRST),
			new Case("chest", FIRST_RIGHT, CHEST_FIRST, BLOCK_FIRST_LEFT),
			new Case("ender_chest", FIRST_LEFT, CHEST_FIRST, BLOCK_FIRST_LEFT),
			new Case("apple", FIRST_RIGHT, GENERATED_FIRST, GENERATED_FIRST),
			new Case("stone", FIRST_RIGHT, BLOCK_FIRST, BLOCK_FIRST),
			new Case("apple", THIRD_RIGHT, GENERATED_THIRD, generatedThird(3)),
			new Case("apple", THIRD_LEFT, GENERATED_THIRD, generatedThird(3)),
			new Case("diamond_boots", THIRD_RIGHT, GENERATED_THIRD, generatedThird(2)),
			new Case("diamond_helmet", THIRD_RIGHT, GENERATED_THIRD, generatedThird(1.5F)),
			new Case("gold_nugget", THIRD_RIGHT, GENERATED_THIRD, generatedThird(1)),
			new Case("fishing_rod", THIRD_RIGHT, ROD_THIRD, ROD_THIRD_1_8_9),
			new Case("fishing_rod", THIRD_LEFT, ROD_THIRD_LEFT, ROD_THIRD_LEFT_1_8_9),
			new Case("warped_fungus_on_a_stick", THIRD_RIGHT, ROD_THIRD, ROD_THIRD_1_8_9),
			new Case("bow", THIRD_RIGHT, AnimationScenarios.transform(-80, 260, -40, -1, -2, 2.5F, 0.9F),
					AnimationScenarios.transform(63.2598F, -78.831F, 108.6975F, -1.5F, -3.5F, 3, 1)),
			new Case("bow", THIRD_LEFT, AnimationScenarios.transform(-80, -280, 40, -1, -2, 2.5F, 0.9F),
					AnimationScenarios.transform(-116.7402F, 78.831F, 71.3025F, -1.5F, -3.5F, 3, 1)),
			new Case("blaze_rod", THIRD_RIGHT, HANDHELD_THIRD, AnimationScenarios.transform(-55, -90, 0, 0, 4, 1.5F, 0.85F)),
			new Case("oak_fence", THIRD_RIGHT, BLOCK_THIRD, AnimationScenarios.transform(90, 0, 0, 0, 2.5F, 0, 0.375F)),
			new Case("crimson_fence", THIRD_RIGHT, BLOCK_THIRD, AnimationScenarios.transform(90, 0, 0, 0, 2.5F, 0, 0.375F)),
			new Case("oak_fence_gate", THIRD_RIGHT, BLOCK_THIRD, AnimationScenarios.transform(80, 90, 0, 0, 2.5F, 0, 0.375F)),
			new Case("anvil", THIRD_RIGHT, BLOCK_THIRD, legacyBlockThird(-0.5F, 2, 0)),
			new Case("stone_button", THIRD_RIGHT, BLOCK_THIRD, legacyBlockThird(0, 0.5F, 1)),
			new Case("white_carpet", THIRD_RIGHT, THIN_THIRD, CARPET_THIRD_1_8_9),
			new Case("oak_trapdoor", THIRD_RIGHT, THIN_THIRD, CARPET_THIRD_1_8_9),
			new Case("daylight_detector", THIRD_RIGHT, THIN_THIRD, CARPET_THIRD_1_8_9),
			new Case("snow", THIRD_RIGHT, THIN_THIRD, CARPET_THIRD_1_8_9),
			new Case("stone_pressure_plate", THIRD_RIGHT, THIN_THIRD, legacyBlockThird(0.0052F, 3.1854F, 2.7277F)),
			new Case("chest", THIRD_RIGHT, AnimationScenarios.transform(75, 315, 0, 0, 2.5F, 0, 0.375F), blockThird1_7_10(135, 2, 0)),
			new Case("diamond_sword", THIRD_RIGHT, HANDHELD_THIRD, HANDHELD_THIRD),
			new Case("stone", THIRD_RIGHT, BLOCK_THIRD, BLOCK_THIRD));

	/** The same with 1.7.10's first-person transforms, checked against 1.7.10's own sequence in the same way. */
	private static final List<Case> CASES_1_7_10 = List.of(
			new Case("diamond_sword", FIRST_RIGHT, GENERATED_FIRST, FLAT_FIRST_1_7_10),
			new Case("diamond_sword", FIRST_LEFT, HANDHELD_FIRST_LEFT, HANDHELD_FIRST_LEFT_1_7_10),
			new Case("bow", FIRST_RIGHT, GENERATED_FIRST, FLAT_FIRST_1_7_10),
			new Case("apple", FIRST_RIGHT, GENERATED_FIRST, FLAT_FIRST_1_7_10),
			new Case("apple", FIRST_LEFT, GENERATED_FIRST, FLAT_FIRST_1_7_10),
			new Case("fishing_rod", FIRST_RIGHT, ROD_FIRST, ROD_FIRST_1_7_10),
			new Case("fishing_rod", FIRST_LEFT, ROD_FIRST_LEFT, ROD_FIRST_LEFT_1_7_10),
			new Case("stone", FIRST_RIGHT, BLOCK_FIRST, blockFirst1_7_10(135, 0)),
			new Case("stone", FIRST_LEFT, BLOCK_FIRST_LEFT, blockFirst1_7_10(315, 0)),
			new Case("oak_stairs", FIRST_RIGHT, AnimationScenarios.transform(0, 45, 0, 0, 0, 0, 0.4F), blockFirst1_7_10(135, 0)),
			new Case("oak_fence", FIRST_RIGHT, BLOCK_FIRST, BLOCK_FIRST),
			new Case("anvil", FIRST_RIGHT, BLOCK_FIRST, BLOCK_FIRST),
			new Case("furnace", FIRST_RIGHT, FRONT_FIRST, blockFirst1_7_10(315, 0)),
			new Case("furnace", FIRST_LEFT, FRONT_FIRST, blockFirst1_7_10(315, 0)),
			new Case("chest", FIRST_RIGHT, CHEST_FIRST, blockFirst1_7_10(135, 0)),
			new Case("chest", FIRST_LEFT, CHEST_FIRST, blockFirst1_7_10(135, 0)),
			new Case("oak_trapdoor", FIRST_RIGHT, THIN_FIRST, blockFirst1_7_10(135, 2.6F)),
			new Case("stone_pressure_plate", FIRST_RIGHT, THIN_FIRST, blockFirst1_7_10(135, 3)),
			new Case("light_weighted_pressure_plate", FIRST_RIGHT, THIN_FIRST, blockFirst1_7_10(135, 3)),
			new Case("white_carpet", FIRST_RIGHT, THIN_FIRST, blockFirst1_7_10(135, 0)),
			new Case("daylight_detector", FIRST_RIGHT, THIN_FIRST, blockFirst1_7_10(135, 0)),
			new Case("diamond_sword", THIRD_RIGHT, HANDHELD_THIRD, HANDHELD_THIRD),
			new Case("apple", THIRD_RIGHT, GENERATED_THIRD, GENERATED_THIRD));

	/**
	 * 1.7.10's third-person transforms, converted from its own sequence ({@code PlayerRenderer.renderMore} and
	 * {@code ItemInHandRenderer.render}) in the same way.
	 */
	private static final List<Case> CASES_THIRD_1_7_10 = List.of(
			new Case("apple", THIRD_RIGHT, GENERATED_THIRD, FLAT_THIRD_1_7_10),
			new Case("apple", THIRD_LEFT, GENERATED_THIRD, FLAT_THIRD_1_7_10),
			new Case("blaze_rod", THIRD_RIGHT, HANDHELD_THIRD, FLAT_THIRD_1_7_10),
			new Case("diamond_sword", THIRD_RIGHT, HANDHELD_THIRD,
					AnimationScenarios.transform(170, -85, -155, 0.1903F, 3.1904F, 2.1609F, 0.9375F)),
			new Case("fishing_rod", THIRD_RIGHT, ROD_THIRD,
					AnimationScenarios.transform(10, 85, 25, -0.1903F, 3.1904F, 1.8391F, 0.9375F)),
			new Case("bow", THIRD_RIGHT, AnimationScenarios.transform(-80, 260, -40, -1, -2, 2.5F, 0.9F),
					AnimationScenarios.transform(103.5943F, -68.5819F, 137.7243F, -1.9384F, -2.1179F, 3.1609F, 0.9375F)),
			new Case("stone", THIRD_RIGHT, BLOCK_THIRD, blockThird1_7_10(45, 2, 0)),
			new Case("oak_stairs", THIRD_RIGHT, BLOCK_THIRD, blockThird1_7_10(45, 2, 0)),
			new Case("oak_stairs", THIRD_LEFT, AnimationScenarios.transform(75, -135, 0, 0, 2.5F, 0, 0.375F),
					blockThird1_7_10(-135, 2, 0)),
			new Case("furnace", THIRD_RIGHT, BLOCK_THIRD, AnimationScenarios.transform(-110, -45, 180, 0, 2, 0, 0.375F)),
			new Case("oak_fence", THIRD_RIGHT, BLOCK_THIRD, blockThird1_7_10(-45, 2, 0)),
			new Case("anvil", THIRD_RIGHT, BLOCK_THIRD, blockThird1_7_10(-45, 2, 0)),
			new Case("chest", THIRD_RIGHT, AnimationScenarios.transform(75, 315, 0, 0, 2.5F, 0, 0.375F),
					blockThird1_7_10(45, 2, 0)),
			new Case("oak_trapdoor", THIRD_RIGHT, THIN_THIRD, blockThird1_7_10(45, 2.8337F, 2.2905F)),
			new Case("stone_pressure_plate", THIRD_RIGHT, THIN_THIRD, blockThird1_7_10(45, 2.9619F, 2.6429F)),
			new Case("white_carpet", THIRD_RIGHT, THIN_THIRD, blockThird1_7_10(45, 2, 0)));

	/** Flat items whose models have a left-hand transform of their own, so both hands hold them as mirror images. */
	private static final List<String> MIRRORED = List.of("diamond_sword", "fishing_rod", "bow", "blaze_rod");

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);

			checkHeldItems(context, CASES_1_8_9, GameVersion.V1_8_9, List.of(Features.FIRST_PERSON_ITEMS, Features.THIRD_PERSON_ITEMS));
			checkHeldItems(context, CASES_1_7_10, GameVersion.V1_7_10, List.of(Features.FIRST_PERSON_ITEMS));
			checkHeldItems(context, CASES_THIRD_1_7_10, GameVersion.V1_7_10, List.of(Features.THIRD_PERSON_ITEMS));
			checkBothHands(context);
			checkEveryItem(context);
			checkBowStretch(context, server, base.offset(0, 0, 4));
			checkSwingWhileUsing(context, server, base.offset(0, 0, 4));
			checkUseDip(context, server, base.offset(0, 0, 4));
			checkHeldCount(context, server);
			checkBlockingArm(context, server, base.offset(0, 0, 4));
			checkCastRod(context, server, base.offset(0, 0, 4));
			AnimationScenarios.Mannequins mannequins = AnimationScenarios.summonMannequins(context, server, base);
			try {
				checkHandOffsets(context, mannequins);
				checkOwnSneakOffset(context, mannequins);
			} finally {
				AnimationScenarios.removeMannequins(server);
			}
		}
		TestSupport.resetConfig(context);
	}

	/** The transforms of {@code cases} now, and with {@code features} at {@code version}. */
	private static void checkHeldItems(final ClientGameTestContext context, final List<Case> cases, final GameVersion version,
			final List<Feature> features) {
		Vector3f[][] current = heldPoints(context, cases);
		features.forEach(feature -> setVersion(context, feature, version));
		Vector3f[][] old = heldPoints(context, cases);
		features.forEach(feature -> setVersion(context, feature, GameVersion.CURRENT));

		for (int index = 0; index < cases.size(); index++) {
			Case held = cases.get(index);
			boolean left = held.display().leftHand();
			String situation = held.item() + " in " + held.display().getSerializedName();
			LOGGER.info("Model center of {} after its display transform, current and {}: {} and {}", situation,
					version.displayName(), AnimationScenarios.center(current[index]), AnimationScenarios.center(old[index]));
			double currentError = AnimationScenarios.distance(current[index], AnimationScenarios.points(held.current(), left));
			double oldError = AnimationScenarios.distance(old[index], AnimationScenarios.points(held.legacy(), left));
			check(currentError < POINT_TOLERANCE, "the current transform of " + situation + " should place the model as the "
					+ "current game's model does, but it is off by " + currentError);
			check(oldError < POINT_TOLERANCE, version.displayName() + "'s transform of " + situation + " should place the "
					+ "model as that version did, but it is off by " + oldError);
		}
	}

	private static Vector3f[][] heldPoints(final ClientGameTestContext context, final List<Case> cases) {
		return cases.stream().map(held -> AnimationScenarios.heldPoints(context, List.of(held.item()), held.display()).getFirst())
				.toArray(Vector3f[][]::new);
	}

	/** In every version, the left hand holds these items as the mirror image of the right hand. */
	private static void checkBothHands(final ClientGameTestContext context) {
		for (GameVersion version : List.of(GameVersion.CURRENT, GameVersion.V1_8_9, GameVersion.V1_7_10)) {
			setVersion(context, Features.FIRST_PERSON_ITEMS, version);
			setVersion(context, Features.THIRD_PERSON_ITEMS, version);
			for (String item : MIRRORED) {
				double first = AnimationScenarios.mirrorError(context, item, FIRST_RIGHT, FIRST_LEFT);
				double third = AnimationScenarios.mirrorError(context, item, THIRD_RIGHT, THIRD_LEFT);
				LOGGER.info("How far {} in the left hand is from the mirror image of the right hand's with {}, in first and "
						+ "third person: {} and {}", item, version.displayName(), first, third);
				check(first < POINT_TOLERANCE && third < POINT_TOLERANCE, "with " + version.displayName() + " the left hand "
						+ "should hold " + item + " as the mirror image of the right hand, but it is off by " + first + " and "
						+ third);
			}
		}
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.CURRENT);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.CURRENT);
	}

	/** An old version that holds an item another way does so in both hands, for every item of the game. */
	private static void checkEveryItem(final ClientGameTestContext context) {
		List<String> items = BuiltInRegistries.ITEM.keySet().stream().map(Identifier::getPath).toList();
		for (GameVersion version : List.of(GameVersion.V1_8_9, GameVersion.V1_7_10)) {
			for (Feature feature : List.of(Features.FIRST_PERSON_ITEMS, Features.THIRD_PERSON_ITEMS)) {
				boolean first = feature == Features.FIRST_PERSON_ITEMS;
				List<String> right = changedItems(context, items, first ? FIRST_RIGHT : THIRD_RIGHT, feature, version);
				List<String> left = changedItems(context, items, first ? FIRST_LEFT : THIRD_LEFT, feature, version);
				LOGGER.info("{} of {} items are held another way with {} of {}", right.size(), items.size(), feature.id(),
						version.displayName());
				check(!right.isEmpty() && right.equals(left), feature.id() + " of " + version.displayName() + " should change "
						+ "the same items in both hands, but changes only in the right hand "
						+ right.stream().filter(item -> !left.contains(item)).toList() + " and only in the left hand "
						+ left.stream().filter(item -> !right.contains(item)).toList());
			}
		}
	}

	private static List<String> changedItems(final ClientGameTestContext context, final List<String> items,
			final ItemDisplayContext display, final Feature feature, final GameVersion version) {
		List<Vector3f[]> current = AnimationScenarios.heldPoints(context, items, display);
		setVersion(context, feature, version);
		List<Vector3f[]> old = AnimationScenarios.heldPoints(context, items, display);
		setVersion(context, feature, GameVersion.CURRENT);
		return IntStream.range(0, items.size())
				.filter(index -> AnimationScenarios.distance(current.get(index), old.get(index)) > POINT_TOLERANCE)
				.mapToObj(items::get).toList();
	}

	/** How a fully drawn bow is stretched, from the first-person pose it is drawn from. */
	private static void checkBowStretch(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		Matrix3f current = AnimationScenarios.drawnBowPose(context, server, spot);
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.V1_8_9);
		Matrix3f old = AnimationScenarios.drawnBowPose(context, server, spot);
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.V1_7_10);
		Matrix3f older = AnimationScenarios.drawnBowPose(context, server, spot);
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.CURRENT);

		// The pose before the stretch and the arm's turn undone after it are the same, so what is left between them is one
		// stretch undone and the other applied.
		Matrix3f stretch = new Matrix3f().scaling(1.0F, 1.0F, BOW_STRETCH);
		Matrix3f turns = new Matrix3f().rotateY(50.0F * Mth.DEG_TO_RAD).rotateZ(335.0F * Mth.DEG_TO_RAD);
		Matrix3f armTurnUndone = new Matrix3f().rotateY(-45.0F * Mth.DEG_TO_RAD);
		Matrix3f expected = new Matrix3f(armTurnUndone).invert().mul(new Matrix3f(stretch).invert())
				.mul(new Matrix3f(turns).invert()).mul(stretch).mul(turns).mul(armTurnUndone);
		Matrix3f actual = new Matrix3f(current).invert().mul(older);
		LOGGER.info("What 1.7.10's stretch of a drawn bow adds to the current one: {}, expected {}", actual, expected);
		check(old.equals(current, STRETCH_TOLERANCE), "1.8.9's bow should be stretched as now, but its pose is " + old
				+ " instead of " + current);
		check(!older.equals(current, 0.01F), "1.7.10's bow should be stretched another way than now");
		check(actual.equals(expected, STRETCH_TOLERANCE), "1.7.10's bow should be stretched by " + expected
				+ " from the current one, but was by " + actual);
	}

	private static void checkSwingWhileUsing(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		// Swings during an item's use only happen with 1.7.10's mining. Each swing would also lower the current hand,
		// which 1.7.10 did not, so the hand stays up as in 1.8.9 and only the swing moves the item.
		setVersion(context, Features.MINING_WHILE_USING, GameVersion.V1_7_10);
		setVersion(context, Features.HAND_DIP, GameVersion.V1_8_9);
		List<FirstPersonPoses.Pose> current = swingPoses(context, server, spot);
		setVersion(context, Features.SWING_WHILE_USING, GameVersion.V1_7_10);
		List<FirstPersonPoses.Pose> old = swingPoses(context, server, spot);
		setVersion(context, Features.SWING_WHILE_USING, GameVersion.CURRENT);
		setVersion(context, Features.MINING_WHILE_USING, GameVersion.CURRENT);
		setVersion(context, Features.HAND_DIP, GameVersion.CURRENT);
		double currentLargest = FirstPersonPoses.largestTurn(current);
		double oldLargest = FirstPersonPoses.largestTurn(old);
		double oldError = 0.0;
		double oldMoved = 0.0;
		FirstPersonPoses.Pose oldRest = FirstPersonPoses.rest(old);
		for (FirstPersonPoses.Pose pose : FirstPersonPoses.swinging(old)) {
			oldError = Math.max(oldError, Math.abs(pose.angleFrom(oldRest) - swingTurn(pose.swing())));
			oldMoved = Math.max(oldMoved, pose.origin().distance(oldRest.origin()));
		}
		LOGGER.info("Largest turn of the shield's first-person pose from its pose at rest while swinging during its use, "
				+ "current and 1.7.10, over {} and {} frames: {} and {} radians; 1.7.10's largest difference from the swing's "
				+ "own turn: {}", FirstPersonPoses.swinging(current).size(), FirstPersonPoses.swinging(old).size(), currentLargest, oldLargest, oldError);
		check(!FirstPersonPoses.swinging(current).isEmpty() && !FirstPersonPoses.swinging(old).isEmpty(), "the arm should swing during the shield's use");
		check(currentLargest < TURN_TOLERANCE, "with the current pose the swing should not turn the shield during its use, "
				+ "but it turned it by " + currentLargest);
		check(oldLargest > 0.3, "with 1.7.10's pose the swing should turn the shield during its use, but only by " + oldLargest);
		check(oldError < TURN_TOLERANCE, "with 1.7.10's pose the shield should turn by the swing's own rotations, but is off by "
				+ oldError + " radians");
		// 1.7.10 turned the item where the arm puts it and left out the swing's shift, so the pose stays where it starts.
		check(oldMoved < 1.0E-4, "with 1.7.10's pose the shield should turn in place, but it moved by " + oldMoved);
	}

	/** Records the first-person poses of a shield raised while the player holds attack on dirt. */
	private static List<FirstPersonPoses.Pose> swingPoses(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		FirstPersonPoses.clear();
		BlockScenarios.useAndMine(context, server, spot, SWING_TICKS);
		return FirstPersonPoses.poses();
	}

	/**
	 * The angle of the rotations 1.7.10's swing turns a right-hand item by: around Y by -20 times sin(swing² π), then
	 * around Z by -20 and around X by -80 times sin(√swing π), in the frame turned by 45 degrees around Y.
	 */
	private static double swingTurn(final float swing) {
		float late = Mth.sin(swing * swing * Mth.PI);
		float early = Mth.sin(Mth.sqrt(swing) * Mth.PI);
		Quaternionf turn = new Quaternionf().rotationY((45.0F + late * -20.0F) * Mth.DEG_TO_RAD)
				.rotateZ(early * -20.0F * Mth.DEG_TO_RAD).rotateX(early * -80.0F * Mth.DEG_TO_RAD).rotateY(-45.0F * Mth.DEG_TO_RAD);
		return turn.angle();
	}

	private static void checkUseDip(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		setVersion(context, Features.SWORD_BLOCK, GameVersion.V1_8_9);
		// Throwing the snowball also swings the arm, which must not lower the hand by itself.
		setVersion(context, Features.HAND_DIP, GameVersion.V1_8_9);
		AnimationScenarios.UseDips current = AnimationScenarios.useDips(context, server, spot);
		setVersion(context, Features.USE_DIP, GameVersion.V1_8_9);
		AnimationScenarios.UseDips old = AnimationScenarios.useDips(context, server, spot);
		setVersion(context, Features.USE_DIP, GameVersion.CURRENT);
		setVersion(context, Features.HAND_DIP, GameVersion.CURRENT);
		setVersion(context, Features.SWORD_BLOCK, GameVersion.CURRENT);
		LOGGER.info("Lowest first-person hand height in the ticks after using an item, current and 1.8.9: {} and {}", current, old);
		check(current.sword() < 0.5F && current.bow() < 0.5F && current.rod() < 0.5F && current.snowball() < 0.5F
				&& current.stickOnBlock() == 1.0F, "the current hand should dip for a sword's block, a bow, a fishing rod, and a "
				+ "snowball, and stay up for a click with a stick, but " + current);
		check(old.sword() == 1.0F && old.bow() == 1.0F && old.rod() == 1.0F, "1.8.9's hand should stay up for a sword's "
				+ "block, a bow, and a fishing rod, but " + old);
		check(old.snowball() < 0.5F && old.stickOnBlock() < 0.5F, "1.8.9's hand should dip for a thrown snowball, and in "
				+ "creative mode for a click on a block, but " + old);
	}

	private static void checkHeldCount(final ClientGameTestContext context, final TestServerContext server) {
		AnimationScenarios.ItemChanges current = AnimationScenarios.itemChanges(context, server);
		setVersion(context, Features.HELD_COUNT, GameVersion.V1_7_10);
		AnimationScenarios.ItemChanges old = AnimationScenarios.itemChanges(context, server);
		setVersion(context, Features.HELD_COUNT, GameVersion.CURRENT);
		LOGGER.info("Lowest first-person hand height in the ticks after the held item changed, current and 1.7.10: {} and {}",
				current, old);
		check(current.count() < 0.5F && current.name() < 0.5F && current.otherItem() < 0.5F, "the current hand should dip for "
				+ "another count, name, and item, but " + current);
		check(current.wear() == 1.0F && current.otherSlot() == 1.0F, "the current hand should stay up when its item wears and "
				+ "for a slot with the same item but more worn, but " + current);
		check(old.count() == 1.0F && old.name() == 1.0F && old.wear() == 1.0F, "1.7.10's hand should stay up for another count "
				+ "and name of the same item and when it wears, but " + old);
		check(old.otherItem() < 0.5F && old.otherSlot() < 0.5F, "1.7.10's hand should dip for another item, and for a slot with "
				+ "the same item but more worn, but " + old);
	}

	/** The arm and the sword of a player who blocks while looking up, seen from outside. */
	private static void checkBlockingArm(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		setVersion(context, Features.SWORD_BLOCK, GameVersion.V1_8_9);
		HeldItemPoses.Pose current = AnimationScenarios.blockingPose(context, server, spot, "minecraft:iron_sword");
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.V1_8_9);
		HeldItemPoses.Pose old = AnimationScenarios.blockingPose(context, server, spot, "minecraft:iron_sword");
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.V1_7_10);
		HeldItemPoses.Pose older = AnimationScenarios.blockingPose(context, server, spot, "minecraft:iron_sword");
		HeldItemPoses.Pose shield = AnimationScenarios.blockingPose(context, server, spot, "minecraft:shield");
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.CURRENT);
		setVersion(context, Features.SWORD_BLOCK, GameVersion.CURRENT);
		LOGGER.info("How far a blocking arm is turned around X and Y, in radians, while its player looks up by {} degrees, "
				+ "current, 1.8.9, 1.7.10, and 1.7.10 with a shield: {}, {}, {}, and {}", AnimationScenarios.BLOCKING_LOOK_UP,
				current.armTurn(), old.armTurn(), older.armTurn(), shield.armTurn());
		double lookUp = Math.toRadians(AnimationScenarios.BLOCKING_LOOK_UP);
		checkArm(current, -BLOCKING_RAISE - lookUp, -BLOCKING_TURN, "the current arm that blocks with a sword");
		checkArm(old, -BLOCKING_RAISE, -BLOCKING_TURN, "1.8.9's arm that blocks with a sword");
		checkArm(older, -BLOCKING_RAISE, 0.0, "1.7.10's arm that blocks with a sword");
		checkArm(shield, -BLOCKING_RAISE - lookUp, -BLOCKING_TURN, "the arm that blocks with a shield, which 1.7.10 did not have,");

		// 1.7.10's own sequence of transforms from the hand to the blocking sword, and the current ones from the hand to where
		// an item starts, which the sword's display transform assumes.
		Matrix4f hand = new Matrix4f().translate(-1.0F / 16.0F, 7.0F / 16.0F, 1.0F / 16.0F);
		Matrix4f start = new Matrix4f().rotateX(-90.0F * Mth.DEG_TO_RAD).rotateY(180.0F * Mth.DEG_TO_RAD)
				.translate(1.0F / 16.0F, 2.0F / 16.0F, -10.0F / 16.0F);
		Matrix4f expected = new Matrix4f(hand).translate(0.05F, 0.0F, -0.1F).rotateY(-50.0F * Mth.DEG_TO_RAD)
				.rotateX(-10.0F * Mth.DEG_TO_RAD).rotateZ(-60.0F * Mth.DEG_TO_RAD).mul(new Matrix4f(hand).invert()).mul(start);
		check(current.itemFromHand().equals(start, SWORD_TOLERANCE) && shield.itemFromHand().equals(start, SWORD_TOLERANCE),
				"a blocking sword now and a shield should not be turned in the hand, but they are drawn from "
						+ current.itemFromHand() + " and " + shield.itemFromHand());
		// 1.8.9 held items half a pixel further out in slim arms, which another test measures.
		check(old.itemFromHand().get3x3(new Matrix3f()).equals(start.get3x3(new Matrix3f()), SWORD_TOLERANCE),
				"1.8.9's blocking sword should not be turned in the hand, but is drawn from " + old.itemFromHand());
		check(older.itemFromHand().equals(expected, SWORD_TOLERANCE), "1.7.10's blocking sword should be drawn from " + expected
				+ " in the hand's frame, but is from " + older.itemFromHand());
	}

	private static void checkArm(final HeldItemPoses.Pose pose, final double expectedX, final double expectedY, final String what) {
		check(Math.abs(pose.armTurn().x() - expectedX) < ARM_TOLERANCE && Math.abs(pose.armTurn().y() - expectedY) < ARM_TOLERANCE,
				what + " should be turned by " + expectedX + " and " + expectedY + " around X and Y, but is by " + pose.armTurn());
	}

	private static void checkCastRod(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		VisualScenarios.castRod(context, server, spot);
		String current = VisualScenarios.shownInHand(context);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.V1_7_10);
		String old = VisualScenarios.shownInHand(context);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.CURRENT);
		VisualScenarios.reelIn(context, server);
		LOGGER.info("What a player with a cast fishing rod holds in third person, current and 1.7.10: {} and {}", current, old);
		check(current.contains("fishing_rod"), "a cast fishing rod should be drawn as one, but was " + current);
		check(old.equals("item/stick"), "1.7.10 should draw a cast fishing rod as a stick, but drew " + old);
	}

	private static void checkHandOffsets(final ClientGameTestContext context, final AnimationScenarios.Mannequins mannequins) {
		HeldItemPoses.Pose[] current = AnimationScenarios.handPoses(context, mannequins);
		setVersion(context, Features.SNEAK_HELD_ITEM, GameVersion.V1_8_9);
		HeldItemPoses.Pose[] sneak = AnimationScenarios.handPoses(context, mannequins);
		setVersion(context, Features.SNEAK_HELD_ITEM, GameVersion.CURRENT);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.V1_8_9);
		HeldItemPoses.Pose[] slim = AnimationScenarios.handPoses(context, mannequins);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.CURRENT);
		String[] names = {"crouching with wide arms", "crouching with slim arms", "standing with wide arms"};
		for (int index = 0; index < names.length; index++) {
			LOGGER.info("Where the stick of the mannequin {} is drawn from in its arm's frame, current, with 1.8.9's sneaking "
					+ "item, and with 1.8.9's third-person items: {}, {}, and {}", names[index], current[index].itemInArm(),
					sneak[index].itemInArm(), slim[index].itemInArm());
			checkOffset(current[index].itemInArm(), HAND_TO_ITEM, "the current stick of the mannequin " + names[index]);
		}
		Vector3f wideSneak = sneakOffset(sneak[0]);
		checkOffset(sneak[0].itemInArm(), wideSneak, "1.8.9's sneaking stick of the crouching mannequin with wide arms");
		checkOffset(sneak[1].itemInArm(), sneakOffset(sneak[1]), "1.8.9's sneaking stick of the crouching mannequin with slim "
				+ "arms");
		checkOffset(sneak[2].itemInArm(), HAND_TO_ITEM, "1.8.9's sneaking stick of the standing mannequin");
		check(wideSneak.distance(HAND_TO_ITEM) > 0.01F, "1.8.9's sneaking stick should be off the hand, but is at " + wideSneak);
		checkOffset(slim[0].itemInArm(), HAND_TO_ITEM, "1.8.9's stick of the mannequin with wide arms");
		check(slim[1].slim() && !slim[0].slim(), "the second mannequin should have slim arms and the first wide ones");
		checkOffset(slim[1].itemInArm(), new Vector3f(HAND_TO_ITEM).add(slim[1].inArm(new Vector3f(SLIM_ARM_OFFSET, 0, 0))),
				"1.8.9's stick of the mannequin with slim arms");
	}

	/** Where 1.8.9 drew a sneaking entity's item from: from its hand before the crouch's drop, slid along the arm. */
	private static Vector3f sneakOffset(final HeldItemPoses.Pose pose) {
		return new Vector3f(HAND_TO_ITEM).add(0.0F, SNEAK_ITEM_SLIDE, 0.0F)
				.add(pose.inArm(new Vector3f(0.0F, -CROUCH_ARM_DROP, 0.0F)));
	}

	private static void checkOffset(final Vector3f actual, final Vector3f expected, final String what) {
		check(actual.distance(expected) < OFFSET_TOLERANCE, "expected " + what + " to be drawn from " + expected
				+ " in its arm's frame, but it is drawn from " + actual);
	}

	private static void checkOwnSneakOffset(final ClientGameTestContext context, final AnimationScenarios.Mannequins mannequins) {
		context.getInput().holdKey(options -> options.keyShift);
		context.waitFor(client -> client.player.isCrouching());
		double current = AnimationScenarios.renderOffsetY(context, -1);
		double currentOther = AnimationScenarios.renderOffsetY(context, mannequins.wideCrouching());
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.V1_8_9);
		double old = AnimationScenarios.renderOffsetY(context, -1);
		double oldOther = AnimationScenarios.renderOffsetY(context, mannequins.wideCrouching());
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.V1_7_10);
		double oldest = AnimationScenarios.renderOffsetY(context, -1);
		double oldestOther = AnimationScenarios.renderOffsetY(context, mannequins.wideCrouching());
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.CURRENT);
		context.getInput().releaseKey(options -> options.keyShift);
		LOGGER.info("Vertical render offset of the player's own sneaking body and of a crouching mannequin, current: {} and {};"
				+ " 1.8.9: {} and {}; 1.7.10: {} and {}", current, currentOther, old, oldOther, oldest, oldestOther);
		checkClose(current, -CROUCH_DROP, "the current offset of the player's own sneaking body");
		checkClose(currentOther, -CROUCH_DROP, "the current offset of a crouching mannequin");
		checkClose(old, 0.0, "1.8.9's offset of the player's own sneaking body");
		checkClose(oldOther, -CROUCH_DROP, "1.8.9's offset of a crouching mannequin, which is not the player");
		checkClose(oldest, MODEL_DROP, "1.7.10's offset of the player's own sneaking body");
		checkClose(oldestOther, MODEL_DROP - CROUCH_DROP, "1.7.10's offset of a crouching mannequin");
	}

	/** 1.7.10's transform of a block in first person, converted, at {@code up} sixteenths up. */
	private static ItemTransform blockFirst1_7_10(final float turn, final float up) {
		return AnimationScenarios.transform(0, turn, 0, 0, up, 0, 0.4F);
	}

	/** 1.7.10's transform of a block in third person, converted, turned by {@code turn} and at a translation in sixteenths. */
	private static ItemTransform blockThird1_7_10(final float turn, final float y, final float z) {
		return AnimationScenarios.transform(70, turn, 0, 0, y, z, 0.375F);
	}

	/** 1.8.9's transform of a flat item in third person, converted: turned around, at {@code up} sixteenths up. */
	private static ItemTransform generatedThird(final float up) {
		return AnimationScenarios.transform(180, 0, 180, 0, up, 1, 0.55F);
	}

	/** 1.8.9's transform of a block in third person, converted, at a translation in sixteenths. */
	private static ItemTransform legacyBlockThird(final float x, final float y, final float z) {
		return AnimationScenarios.transform(75.9981F, 44.136F, -0.1489F, x, y, z, 0.375F);
	}

	/** An item, the hand and view it is held in, and its expected transforms with the current and with the old version. */
	private record Case(String item, ItemDisplayContext display, ItemTransform current, ItemTransform legacy) {
	}
}
