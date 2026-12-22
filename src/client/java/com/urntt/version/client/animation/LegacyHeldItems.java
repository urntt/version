package com.urntt.version.client.animation;

import com.urntt.version.VersionRules;
import com.urntt.version.client.mixin.animation.ItemStackRenderStateAccessor;
import com.urntt.version.client.mixin.animation.LayerRenderStateAccessor;
import com.urntt.version.client.mixin.animation.PlayerModelAccessor;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.tags.BlockItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * How Minecraft 1.8.9 placed held items, for {@link Features#FIRST_PERSON_ITEMS}, {@link Features#THIRD_PERSON_ITEMS},
 * and {@link Features#SNEAK_HELD_ITEM}. See {@code docs/behavior.md}.
 *
 * <p>Both versions place an item with its model's display transform after the arm's own transform. 1.8.9 applied
 * the transform as translation, then rotations around Y, X, and Z, then scale, between a scale of 2 and one of 0.5;
 * in first person it came after a turn of 45 degrees and a scale of 0.4 that the current game leaves out, and in third
 * person after a different offset from the hand. The current game applies translation, rotations around X, Y, and Z,
 * and scale, after a turn of the hand's frame by -90 degrees around X and 180 around Y. So 1.8.9's transform of each
 * group of items is converted once into the current frame, and replaces the current game's own transform where the
 * item's model still has the vanilla one, so that resource packs that change it keep their change. With those
 * transforms every first-person pose (swinging, eating, drawing a bow, blocking) comes out as 1.8.9's.
 *
 * <p>1.8.9 had no left hand. In the left hand the converted transform is mirrored as the current game mirrors the
 * model's own ({@link Rule#of}).
 */
public final class LegacyHeldItems {
	private static final float SAME = 1.0E-4F;
	private static final float PIXEL = 1.0F / 16.0F;
	/** How far the current game moves the arms down while crouching, in blocks ({@code HumanoidModel.setupAnim}). */
	private static final float CROUCH_ARM_DROP = 3.2F / 16.0F;
	/** How far 1.8.9 moved a sneaking entity's held item along its arm ({@code HeldItemFeatureRenderer}). */
	private static final float SNEAK_ITEM_SLIDE = 0.203125F;
	/** How much further out than now 1.8.9 held items in slim arms: one pixel then, half a pixel now. */
	private static final float SLIM_ARM_OFFSET = 0.5F / 16.0F;

	/** The current game's display transforms that these rules replace, as the vanilla models define them. */
	private static final ItemTransform GENERATED_THIRD = vanilla(0, 0, 0, 0, 3, 1, 0.55F);
	private static final ItemTransform HANDHELD_THIRD_RIGHT = vanilla(0, -90, 55, 0, 4, 0.5F, 0.85F);
	private static final ItemTransform HANDHELD_THIRD_LEFT = vanilla(0, 90, -55, 0, 4, 0.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_RIGHT = vanilla(0, 90, 55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_THIRD_LEFT = vanilla(0, -90, -55, 0, 4, 2.5F, 0.85F);
	private static final ItemTransform ROD_FIRST_RIGHT = vanilla(0, 90, 25, 0, 1.6F, 0.8F, 0.68F);
	private static final ItemTransform ROD_FIRST_LEFT = vanilla(0, -90, -25, 0, 1.6F, 0.8F, 0.68F);
	private static final ItemTransform BOW_THIRD_RIGHT = vanilla(-80, 260, -40, -1, -2, 2.5F, 0.9F);
	private static final ItemTransform BOW_THIRD_LEFT = vanilla(-80, -280, 40, -1, -2, 2.5F, 0.9F);
	private static final ItemTransform BLOCK_THIRD = vanilla(75, 45, 0, 0, 2.5F, 0, 0.375F);
	private static final ItemTransform THIN_BLOCK_THIRD = vanilla(75, 45, 0, 0, 2.5F, 2, 0.375F);
	private static final ItemTransform THIN_BLOCK_FIRST_RIGHT = vanilla(0, 45, 0, 0, 4.2F, 0, 0.4F);
	private static final ItemTransform THIN_BLOCK_FIRST_LEFT = vanilla(0, 225, 0, 0, 4.2F, 0, 0.4F);

	/** 1.8.9's flat items whose third-person transform held them a little further back than the rest. */
	private static final Set<Item> BACK_2_5 = Set.of(Items.BOWL, Items.CHAINMAIL_BOOTS, Items.DIAMOND_BOOTS,
			Items.GOLDEN_BOOTS, Items.IRON_BOOTS, Items.LEATHER_BOOTS, Items.DYE.pick(DyeColor.GRAY),
			Items.DYE.pick(DyeColor.LIGHT_BLUE), Items.DYE.pick(DyeColor.MAGENTA), Items.DYE.pick(DyeColor.PINK),
			Items.DYE.pick(DyeColor.PURPLE), Items.MELON_SEEDS, Items.MUSHROOM_STEW, Items.NETHER_WART,
			Items.PUMPKIN_SEEDS, Items.RABBIT_STEW, Items.WHEAT_SEEDS);
	private static final Set<Item> BACK_2_25 = Set.of(Items.CHAINMAIL_HELMET, Items.DIAMOND_HELMET, Items.GOLDEN_HELMET,
			Items.IRON_HELMET, Items.LEATHER_HELMET, Items.GHAST_TEAR, Items.RABBIT_FOOT);

	private static final List<Rule> FIRST_PERSON = List.of(
			Rule.of(stack -> true, ROD_FIRST_RIGHT, ROD_FIRST_LEFT, firstPerson(0, 45, 25, 0, 4, 2, 1.7F)),
			Rule.of(stack -> stack.is(BlockItemTags.TRAPDOORS.item()) || stack.is(Items.DAYLIGHT_DETECTOR),
					THIN_BLOCK_FIRST_RIGHT, THIN_BLOCK_FIRST_LEFT, firstPerson(0, 0, 0, 0, 5, 0, 1)));

	private static final List<Rule> THIRD_PERSON = List.of(
			Rule.of(stack -> BACK_2_5.contains(stack.getItem()), GENERATED_THIRD, GENERATED_THIRD,
					thirdPerson(-90, 0, 0, 0, 1, -2.5F, 0.55F)),
			Rule.of(stack -> BACK_2_25.contains(stack.getItem()), GENERATED_THIRD, GENERATED_THIRD,
					thirdPerson(-90, 0, 0, 0, 1, -2.25F, 0.55F)),
			Rule.of(stack -> stack.is(Items.GOLD_NUGGET), GENERATED_THIRD, GENERATED_THIRD,
					thirdPerson(-90, 0, 0, 0, 1, -2, 0.55F)),
			// A goat horn has other items' transform in the left hand only, because its right hand's is already turned around.
			Rule.of(stack -> !stack.is(Items.GOAT_HORN), GENERATED_THIRD, GENERATED_THIRD,
					thirdPerson(-90, 0, 0, 0, 1, -3, 0.55F)),
			Rule.of(stack -> true, ROD_THIRD_RIGHT, ROD_THIRD_LEFT, thirdPerson(180, 90, -35, 0, 0, -3.5F, 0.85F)),
			Rule.of(stack -> true, BOW_THIRD_RIGHT, BOW_THIRD_LEFT, thirdPerson(5, 80, -45, 0.75F, 0, 0.25F, 1)),
			Rule.of(stack -> stack.is(Items.BLAZE_ROD), HANDHELD_THIRD_RIGHT, HANDHELD_THIRD_LEFT,
					thirdPerson(0, 90, -35, 0, 0.75F, -3.5F, 0.85F)),
			Rule.of(stack -> stack.is(BlockItemTags.FENCES.item()), BLOCK_THIRD, BLOCK_THIRD,
					thirdPerson(0, 0, 180, 0, 1.5F, -2.75F, 0.375F)),
			Rule.of(stack -> stack.is(BlockItemTags.FENCE_GATES.item()), BLOCK_THIRD, BLOCK_THIRD,
					thirdPerson(0, -90, 170, 0, 1.5F, -2.75F, 0.375F)),
			Rule.of(stack -> stack.is(BlockItemTags.ANVIL.item()), BLOCK_THIRD, BLOCK_THIRD,
					thirdPerson(10, -45, 170, 0.25F, 1.5F, -2.5F, 0.375F)),
			Rule.of(stack -> stack.is(BlockItemTags.BUTTONS.item()), BLOCK_THIRD, BLOCK_THIRD,
					thirdPerson(10, -45, 170, 0, 1, -1.75F, 0.375F)),
			Rule.of(stack -> stack.is(BlockItemTags.WOOL_CARPETS.item()) || stack.is(BlockItemTags.TRAPDOORS.item())
					|| stack.is(Items.DAYLIGHT_DETECTOR) || stack.is(Items.SNOW), THIN_BLOCK_THIRD, THIN_BLOCK_THIRD,
					thirdPerson(10, -45, 170, 0, 0.25F, -2.75F, 0.375F)));

	private LegacyHeldItems() {
	}

	/**
	 * Replaces the display transforms of the layers of {@code state}, just resolved for {@code stack} in {@code context},
	 * with 1.8.9's where its features apply.
	 */
	public static void apply(final ItemStackRenderState state, final ItemStack stack, final ItemDisplayContext context) {
		List<Rule> rules;
		Feature feature;
		switch (context) {
			case FIRST_PERSON_RIGHT_HAND, FIRST_PERSON_LEFT_HAND -> {
				rules = FIRST_PERSON;
				feature = Features.FIRST_PERSON_ITEMS;
			}
			case THIRD_PERSON_RIGHT_HAND, THIRD_PERSON_LEFT_HAND -> {
				rules = THIRD_PERSON;
				feature = Features.THIRD_PERSON_ITEMS;
			}
			default -> {
				return;
			}
		}
		if (!VersionRules.clientIs(feature, GameVersion.V1_8_9)) {
			return;
		}
		boolean leftHand = context.leftHand();
		ItemStackRenderStateAccessor layers = (ItemStackRenderStateAccessor) state;
		for (int index = 0; index < layers.version$getActiveLayerCount(); index++) {
			ItemStackRenderState.LayerRenderState layer = layers.version$getLayers()[index];
			ItemTransform current = ((LayerRenderStateAccessor) layer).version$getItemTransform();
			for (Rule rule : rules) {
				if (same(current, leftHand ? rule.currentLeft() : rule.currentRight()) && rule.items().test(stack)) {
					layer.setItemTransform(leftHand ? rule.legacyLeft() : rule.legacyRight());
					break;
				}
			}
		}
	}

	/**
	 * How far 1.8.9 placed a held item in third person from where the current game places it, in the frame the item is
	 * then drawn in: for a sneaking entity, the arm's drop undone and the slide along the arm added
	 * ({@link Features#SNEAK_HELD_ITEM}); for slim arms, the extra half pixel ({@link Features#THIRD_PERSON_ITEMS}).
	 *
	 * @return the offset, or null if there is none
	 */
	public static @Nullable Vector3f handOffset(final Object parentModel, final ArmedEntityRenderState state,
			final HumanoidArm arm) {
		if (!(parentModel instanceof HumanoidModel<?> model)) {
			return null;
		}
		boolean sneaking = state instanceof HumanoidRenderState humanoid && humanoid.isCrouching
				&& VersionRules.clientIs(Features.SNEAK_HELD_ITEM, GameVersion.V1_8_9);
		boolean slim = model instanceof PlayerModel && ((PlayerModelAccessor) model).version$isSlim()
				&& VersionRules.clientIs(Features.THIRD_PERSON_ITEMS, GameVersion.V1_8_9);
		if (!sneaking && !slim) {
			return null;
		}
		// The parts of the offset that 1.8.9 had before the arm's rotation, in the model's space.
		Vector3f beforeArm = new Vector3f(slim ? (arm == HumanoidArm.RIGHT ? SLIM_ARM_OFFSET : -SLIM_ARM_OFFSET) : 0.0F,
				sneaking ? -CROUCH_ARM_DROP : 0.0F, 0.0F);
		ModelPart part = model.getArm(arm);
		Vector3f offset = new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot).conjugate().transform(beforeArm);
		if (sneaking) {
			offset.add(0.0F, SNEAK_ITEM_SLIDE, 0.0F);
		}
		// Into the frame the current game turns the hand's frame into before it draws the item.
		return new Quaternionf().rotationY(-Mth.PI).rotateX(Mth.HALF_PI).transform(offset);
	}

	/** A vanilla model's display transform: rotation in degrees, translation in sixteenths, and scale. */
	private static ItemTransform vanilla(final float rotationX, final float rotationY, final float rotationZ,
			final float translationX, final float translationY, final float translationZ, final float scale) {
		return new ItemTransform(new Vector3f(rotationX, rotationY, rotationZ),
				new Vector3f(translationX, translationY, translationZ).mul(PIXEL), new Vector3f(scale));
	}

	/**
	 * 1.8.9's first-person transform in the current frame: its arm's extra turn of 45 degrees around Y and scale of 0.4,
	 * its scale of 2 for every model, the transform itself, and its scale of 0.5 before drawing.
	 */
	private static Matrix4f firstPerson(final float rotationX, final float rotationY, final float rotationZ,
			final float translationX, final float translationY, final float translationZ, final float scale) {
		Matrix4f transform = new Matrix4f().rotateY(45.0F * Mth.DEG_TO_RAD).scale(0.4F * 2.0F);
		return legacy(transform, rotationX, rotationY, rotationZ, translationX, translationY, translationZ, scale);
	}

	/**
	 * 1.8.9's third-person transform in the current frame: the current frame turned back (-90 degrees around X, 180
	 * around Y, and its offset from the hand), 1.8.9's offset from the hand, its scale of 2, the transform itself, and
	 * its scale of 0.5 before drawing.
	 */
	private static Matrix4f thirdPerson(final float rotationX, final float rotationY, final float rotationZ,
			final float translationX, final float translationY, final float translationZ, final float scale) {
		Matrix4f transform = new Matrix4f().translate(-PIXEL, -2.0F * PIXEL, 10.0F * PIXEL).rotateY(-Mth.PI)
				.rotateX(Mth.HALF_PI).translate(-PIXEL, 7.0F * PIXEL, PIXEL).scale(2.0F);
		return legacy(transform, rotationX, rotationY, rotationZ, translationX, translationY, translationZ, scale);
	}

	/** Appends a 1.8.9 display transform, as 1.8.9 applied it, and its scale of 0.5 before drawing. */
	private static Matrix4f legacy(final Matrix4f before, final float rotationX, final float rotationY,
			final float rotationZ, final float translationX, final float translationY, final float translationZ,
			final float scale) {
		return before.translate(translationX * PIXEL, translationY * PIXEL, translationZ * PIXEL)
				.rotateY(rotationY * Mth.DEG_TO_RAD).rotateX(rotationX * Mth.DEG_TO_RAD).rotateZ(rotationZ * Mth.DEG_TO_RAD)
				.scale(scale * 0.5F);
	}

	/** The display transform, as the current game applies one, that equals {@code transform}: a turn and a scale. */
	private static ItemTransform decompose(final Matrix4f transform) {
		float scale = transform.getScale(new Vector3f()).x();
		Matrix3f rotation = transform.get3x3(new Matrix3f()).scale(1.0F / scale);
		// The rotation is X, then Y, then Z, as Quaternionf.rotationXYZ builds it. Its element in row r and column c is
		// m<c><r>. At 90 degrees around Y only the sum of the other two turns matters, so the one around Z is left at 0.
		float sinY = Math.clamp(rotation.m20(), -1.0F, 1.0F);
		float x;
		float z;
		if (Math.abs(sinY) > 1.0F - 1.0E-6F) {
			x = (float) Math.atan2(rotation.m12(), rotation.m11());
			z = 0.0F;
		} else {
			x = (float) Math.atan2(-rotation.m21(), rotation.m22());
			z = (float) Math.atan2(-rotation.m10(), rotation.m00());
		}
		Vector3f degrees = new Vector3f(x, (float) Math.asin(sinY), z).mul(Mth.RAD_TO_DEG);
		return new ItemTransform(degrees, transform.getTranslation(new Vector3f()), new Vector3f(scale));
	}

	private static boolean same(final ItemTransform first, final ItemTransform second) {
		return first.rotation().equals(second.rotation(), SAME) && first.translation().equals(second.translation(), SAME)
				&& first.scale().equals(second.scale(), SAME);
	}

	/**
	 * Items in a group, the current game's transform for them in the right and in the left hand, and the old versions'
	 * in the current frame, which replace them.
	 */
	private record Rule(Predicate<ItemStack> items, ItemTransform currentRight, ItemTransform currentLeft,
			ItemTransform legacyRight, ItemTransform legacyLeft) {
		/**
		 * A rule that mirrors {@code legacy} for the left hand the way the model's own transforms are mirrored. The game
		 * mirrors a left-hand transform but not the model itself. A model that only defines the right-hand transform,
		 * such as an apple's, is therefore seen from its other side in the left hand. One that also defines the left-hand
		 * transform turns itself by 180 degrees there, so that a sword or a fishing rod points the same way in both.
		 */
		private static Rule of(final Predicate<ItemStack> items, final ItemTransform currentRight,
				final ItemTransform currentLeft, final Matrix4f legacy) {
			ItemTransform right = decompose(legacy);
			return new Rule(items, currentRight, currentLeft, right,
					same(currentRight, currentLeft) ? right : decompose(new Matrix4f(legacy).rotateY(Mth.PI)));
		}
	}
}
