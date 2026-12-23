package com.urntt.version.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.urntt.version.VersionRules;
import com.urntt.version.client.mixin.animation.ItemStackRenderStateAccessor;
import com.urntt.version.client.mixin.animation.LayerRenderStateAccessor;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix3f;

/**
 * Items that are drawn in the world on their own: dropped ones ({@link Features#DROPPED_ITEMS} and
 * {@link Features#FLAT_DROPPED_ITEMS}, {@code ItemEntityRenderer} in 1.8.9 and {@code ItemRenderer} in 1.7.10), thrown
 * ones ({@link Features#THROWN_ITEMS}, {@code FlyingItemEntityRenderer} in 1.8.9), and fireballs ({@link Features#FIREBALLS}).
 *
 * <p>The older versions placed an item by its middle. The current models bring a display transform for the ground, which
 * lifts the item's middle, so that lift is taken off here.
 */
public final class LegacyItemEntities {
	/** What both old versions started the random offsets of a stack's copies from; now it depends on the item. */
	private static final long SEED = 187L;
	/** An item with less depth than this is flat, as the current game decides it. */
	private static final double FLAT_DEPTH = 0.0625;

	/** How high above the bobbing both kinds of items had their middle. */
	private static final float MIDDLE_1_8_9 = 0.25F;
	/** 1.7.10's item entities had their position 1/8 above their bottom, which let both kinds just touch the ground. */
	private static final float FLAT_MIDDLE_1_7_10 = 0.25F;
	private static final float BLOCK_MIDDLE_1_7_10 = 0.125F;

	private static final float SPREAD_1_8_9 = 0.15F;
	private static final float SPREAD_1_7_10 = 0.2F;
	private static final float FACING_SPREAD = 0.15F;

	/** The distance between the copies of a flat item, from one middle to the next. */
	private static final float SPACING_1_8_9 = 0.046875F;
	private static final float SPACING_1_7_10 = (0.0625F + 0.021875F) / 2.0F;
	/** 1.7.10 drew half of the space between two copies in front of the first one, and each copy behind its place. */
	private static final float SHIFT_1_7_10 = SPACING_1_7_10 / 2.0F - 0.0625F / 4.0F;

	/** How deep a sprite that faces the player is drawn. It had no depth at all, but the current models have two sides. */
	private static final float SPRITE_DEPTH = 0.01F;

	/** How much larger 1.8.9's fireballs were: 2 blocks instead of 1.5, and half a block instead of 3/8. */
	private static final float FIREBALL_SCALE_1_8_9 = 4.0F / 3.0F;

	private LegacyItemEntities() {
	}

	/** Chooses how many copies of a stack of {@code count} items are drawn. The state already holds the item's model. */
	public static void extract(final ItemEntityRenderState state, final int count) {
		boolean flat = isFlat(state.item);
		if (flat && facesPlayer()) {
			state.count = copies(count, 1, 5, 20, 40);
		} else if (VersionRules.clientIs(Features.DROPPED_ITEMS, GameVersion.V1_7_10)) {
			state.count = flat ? copies(count, 1, 15, 31) : copies(count, 1, 5, 20, 40);
		}
	}

	/** One copy, and one more for each of {@code limits} that {@code count} is above. */
	private static int copies(final int count, final int... limits) {
		int copies = 1;
		for (int limit : limits) {
			if (count > limit) {
				copies++;
			}
		}
		return copies;
	}

	/** How high the dropped item is drawn, instead of {@code current}, before its display transform. */
	public static float height(final ItemEntityRenderState state, final float current) {
		GameVersion version = VersionRules.client(Features.DROPPED_ITEMS);
		if (version == GameVersion.CURRENT) {
			return current;
		}
		float bob = Mth.sin(state.ageInTicks / 10.0F + state.bobOffset) * 0.1F + 0.1F;
		float middle = version == GameVersion.V1_8_9 ? MIDDLE_1_8_9 : isFlat(state.item) ? FLAT_MIDDLE_1_7_10 : BLOCK_MIDDLE_1_7_10;
		return bob + middle - lift(state.item);
	}

	/** Whether the dropped item turns to the player instead of spinning. */
	public static boolean facesPlayer(final ItemEntityRenderState state) {
		return facesPlayer() && isFlat(state.item);
	}

	private static boolean facesPlayer() {
		return VersionRules.clientIs(Features.FLAT_DROPPED_ITEMS, GameVersion.V1_7_10);
	}

	/**
	 * Draws the copies of a dropped stack as an older version did.
	 *
	 * @return whether it did; otherwise the current game has to draw them
	 */
	public static boolean submitCopies(final ItemEntityRenderState state, final PoseStack poseStack,
			final SubmitNodeCollector collector, final CameraRenderState camera, final RandomSource random) {
		GameVersion version = VersionRules.client(Features.DROPPED_ITEMS);
		boolean facing = facesPlayer(state);
		if (version == GameVersion.CURRENT && !facing) {
			return false;
		}
		boolean flat = isFlat(state.item);
		float spread = facing ? FACING_SPREAD : version == GameVersion.V1_7_10 ? SPREAD_1_7_10 : SPREAD_1_8_9;
		float spacing = version == GameVersion.V1_7_10 ? SPACING_1_7_10 : SPACING_1_8_9;
		float first = -spacing * (state.count - 1) / 2.0F + (version == GameVersion.V1_7_10 ? SHIFT_1_7_10 : 0.0F);
		random.setSeed(SEED);
		for (int copy = 0; copy < state.count; copy++) {
			poseStack.pushPose();
			if (flat && !facing) {
				poseStack.translate(0.0F, 0.0F, first + copy * spacing);
			} else if (copy > 0) {
				poseStack.translate(offset(random, spread), offset(random, spread), offset(random, spread));
			}
			if (facing) {
				turnToPlayer(poseStack, camera);
			}
			state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		return true;
	}

	private static float offset(final RandomSource random, final float spread) {
		return (random.nextFloat() * 2.0F - 1.0F) * spread;
	}

	/** Turns around the vertical axis only, and lights the sprite from above whichever way it faces. */
	private static void turnToPlayer(final PoseStack poseStack, final CameraRenderState camera) {
		Matrix3f normal = new Matrix3f(poseStack.last().normal());
		poseStack.rotateDegrees(Axis.YP, 180.0F - camera.yRot);
		poseStack.scale(1.0F, 1.0F, SPRITE_DEPTH);
		poseStack.last().normal().set(normal.rotateX(-Mth.HALF_PI));
	}

	/**
	 * {@link Features#THROWN_ITEMS}: after the current game turned a thrown item to the camera, 1.8.9 showed its back and
	 * had its middle, not its lower edge, where the entity is.
	 */
	public static void placeThrown(final ItemStackRenderState item, final PoseStack poseStack) {
		if (VersionRules.clientIs(Features.THROWN_ITEMS, GameVersion.V1_8_9)) {
			poseStack.rotateDegrees(Axis.YP, 180.0F);
			poseStack.translate(0.0F, -lift(item), 0.0F);
		}
	}

	/**
	 * {@link Features#FIREBALLS}: after the current game turned a fireball to the camera, 1.8.9 drew it larger, without
	 * depth, and lit from above whichever way it faced ({@code class_904}).
	 */
	public static void placeFireball(final ItemStackRenderState item, final PoseStack poseStack) {
		if (!VersionRules.clientIs(Features.FIREBALLS, GameVersion.V1_8_9)) {
			return;
		}
		boolean flat = isFlat(item);
		Matrix3f normal = new Matrix3f(poseStack.last().normal());
		poseStack.scale(FIREBALL_SCALE_1_8_9, FIREBALL_SCALE_1_8_9, flat ? SPRITE_DEPTH : FIREBALL_SCALE_1_8_9);
		if (flat) {
			poseStack.last().normal().set(normal.rotateX(-Mth.HALF_PI));
		}
	}

	private static boolean isFlat(final ItemStackRenderState item) {
		return item.getModelBoundingBox().getZsize() <= FLAT_DEPTH;
	}

	/** How far the item's display transform lifts its middle. */
	private static float lift(final ItemStackRenderState item) {
		return item.isEmpty() ? 0.0F : ((LayerRenderStateAccessor) ((ItemStackRenderStateAccessor) item).version$getLayers()[0])
				.version$getItemTransform().translation().y();
	}
}
