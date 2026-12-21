package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Vector3f;

/**
 * Measures the animation features in a singleplayer world, each in both of its versions: the display transforms the
 * game resolves for held items in both hands, in first and in third person; where mannequins' held items are drawn
 * from, relative to their hands; and the offset the player's own sneaking body is drawn at.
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
	/** The drop vanilla draws a crouching player with. */
	private static final double CROUCH_DROP = 2.0 / 16.0;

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
	private static final ItemTransform THIN_FIRST = AnimationScenarios.transform(0, 45, 0, 0, 4.2F, 0, 0.4F);
	private static final ItemTransform THIN_FIRST_1_8_9 = AnimationScenarios.transform(0, 45, 0, 0, 4, 0, 0.4F);
	private static final ItemTransform GENERATED_FIRST = AnimationScenarios.transform(0, -90, 25, 1.13F, 3.2F, 1.13F, 0.68F);
	private static final ItemTransform BLOCK_FIRST = AnimationScenarios.transform(0, 45, 0, 0, 0, 0, 0.4F);
	private static final ItemTransform GENERATED_THIRD = AnimationScenarios.transform(0, 0, 0, 0, 3, 1, 0.55F);
	private static final ItemTransform ROD_THIRD = AnimationScenarios.transform(0, 90, 55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_LEFT = AnimationScenarios.transform(0, -90, -55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_1_8_9 = AnimationScenarios.transform(55, 90, 0, 0, 4, 3, 0.85F);
	private static final ItemTransform HANDHELD_THIRD = AnimationScenarios.transform(0, -90, 55, 0, 4, 0.5F, 0.85F);
	private static final ItemTransform BLOCK_THIRD = AnimationScenarios.transform(75, 45, 0, 0, 2.5F, 0, 0.375F);
	private static final ItemTransform THIN_THIRD = AnimationScenarios.transform(75, 45, 0, 0, 2.5F, 2, 0.375F);
	private static final ItemTransform CARPET_THIRD_1_8_9 = legacyBlockThird(0, 2.5F, 2.5F);

	private static final List<Case> CASES = List.of(
			new Case("fishing_rod", FIRST_RIGHT, ROD_FIRST, ROD_FIRST_1_8_9),
			new Case("fishing_rod", FIRST_LEFT, ROD_FIRST_LEFT, ROD_FIRST_1_8_9),
			new Case("oak_trapdoor", FIRST_RIGHT, THIN_FIRST, THIN_FIRST_1_8_9),
			new Case("daylight_detector", FIRST_RIGHT, THIN_FIRST, THIN_FIRST_1_8_9),
			new Case("apple", FIRST_RIGHT, GENERATED_FIRST, GENERATED_FIRST),
			new Case("stone", FIRST_RIGHT, BLOCK_FIRST, BLOCK_FIRST),
			new Case("apple", THIRD_RIGHT, GENERATED_THIRD, generatedThird(3)),
			new Case("apple", THIRD_LEFT, GENERATED_THIRD, generatedThird(3)),
			new Case("diamond_boots", THIRD_RIGHT, GENERATED_THIRD, generatedThird(2)),
			new Case("diamond_helmet", THIRD_RIGHT, GENERATED_THIRD, generatedThird(1.5F)),
			new Case("gold_nugget", THIRD_RIGHT, GENERATED_THIRD, generatedThird(1)),
			new Case("fishing_rod", THIRD_RIGHT, ROD_THIRD, ROD_THIRD_1_8_9),
			new Case("fishing_rod", THIRD_LEFT, ROD_THIRD_LEFT, ROD_THIRD_1_8_9),
			new Case("warped_fungus_on_a_stick", THIRD_RIGHT, ROD_THIRD, ROD_THIRD_1_8_9),
			new Case("bow", THIRD_RIGHT, AnimationScenarios.transform(-80, 260, -40, -1, -2, 2.5F, 0.9F),
					AnimationScenarios.transform(63.2598F, -78.831F, 108.6975F, -1.5F, -3.5F, 3, 1)),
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
			new Case("diamond_sword", THIRD_RIGHT, HANDHELD_THIRD, HANDHELD_THIRD),
			new Case("stone", THIRD_RIGHT, BLOCK_THIRD, BLOCK_THIRD));

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);

			checkHeldItems(context);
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

	private static void checkHeldItems(final ClientGameTestContext context) {
		Vector3f[][] current = new Vector3f[CASES.size()][];
		for (int index = 0; index < CASES.size(); index++) {
			current[index] = AnimationScenarios.heldPoints(context, CASES.get(index).item(), CASES.get(index).display());
		}
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.V1_8_9);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.V1_8_9);
		Vector3f[][] old = new Vector3f[CASES.size()][];
		for (int index = 0; index < CASES.size(); index++) {
			old[index] = AnimationScenarios.heldPoints(context, CASES.get(index).item(), CASES.get(index).display());
		}
		setVersion(context, Features.FIRST_PERSON_ITEMS, GameVersion.CURRENT);
		setVersion(context, Features.THIRD_PERSON_ITEMS, GameVersion.CURRENT);

		for (int index = 0; index < CASES.size(); index++) {
			Case held = CASES.get(index);
			boolean left = held.display().leftHand();
			String situation = held.item() + " in " + held.display().getSerializedName();
			LOGGER.info("Model center of {} after its display transform, current and 1.8.9: {} and {}", situation,
					AnimationScenarios.center(current[index]), AnimationScenarios.center(old[index]));
			double currentError = AnimationScenarios.distance(current[index], AnimationScenarios.points(held.current(), left));
			double oldError = AnimationScenarios.distance(old[index], AnimationScenarios.points(held.legacy(), left));
			check(currentError < POINT_TOLERANCE, "the current transform of " + situation + " should place the model as the "
					+ "current game's model does, but it is off by " + currentError);
			check(oldError < POINT_TOLERANCE, "1.8.9's transform of " + situation + " should place the model as 1.8.9 did, "
					+ "but it is off by " + oldError);
		}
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
		setVersion(context, Features.OWN_SNEAK_OFFSET, GameVersion.CURRENT);
		context.getInput().releaseKey(options -> options.keyShift);
		LOGGER.info("Vertical render offset of the player's own sneaking body and of a crouching mannequin, current: {} and {};"
				+ " 1.8.9: {} and {}", current, currentOther, old, oldOther);
		checkClose(current, -CROUCH_DROP, "the current offset of the player's own sneaking body");
		checkClose(currentOther, -CROUCH_DROP, "the current offset of a crouching mannequin");
		checkClose(old, 0.0, "1.8.9's offset of the player's own sneaking body");
		checkClose(oldOther, -CROUCH_DROP, "1.8.9's offset of a crouching mannequin, which is not the player");
	}

	/** 1.8.9's transform of a flat item in third person, converted: turned around, at {@code up} sixteenths up. */
	private static ItemTransform generatedThird(final float up) {
		return AnimationScenarios.transform(180, 0, 180, 0, up, 1, 0.55F);
	}

	/** 1.8.9's transform of a block in third person, converted, at a translation in sixteenths. */
	private static ItemTransform legacyBlockThird(final float x, final float y, final float z) {
		return AnimationScenarios.transform(75.9981F, 44.136F, -0.1489F, x, y, z, 0.375F);
	}

	/** An item, the hand and view it is held in, and its expected transforms with the current version and with 1.8.9's. */
	private record Case(String item, ItemDisplayContext display, ItemTransform current, ItemTransform legacy) {
	}
}
