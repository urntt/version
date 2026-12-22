package com.urntt.version.gametest;

import com.urntt.version.client.mixin.animation.PlayerModelAccessor;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The poses the test-only {@code ItemInHandLayerRecorderMixin} records for the right hands of avatars (players and
 * mannequins) as they are drawn: the hand's pose, the arm's rotation, whether the arms are slim, and the pose the held
 * item is drawn from.
 */
public final class HeldItemPoses {
	private static final Map<Integer, Hand> HANDS = new ConcurrentHashMap<>();
	private static final Map<Integer, Pose> POSES = new ConcurrentHashMap<>();

	private HeldItemPoses() {
	}

	/** An avatar's right hand while it is drawn, waiting for its item. */
	private record Hand(Matrix4f pose, Quaternionf armRotation, boolean slim) {
	}

	/**
	 * Where an avatar's right hand and its held item were drawn.
	 *
	 * @param hand the pose at the hand, in the arm's frame
	 * @param item the pose the item is drawn from, before its own transform
	 * @param armRotation the arm's rotation in the model
	 * @param slim whether the model has slim arms
	 */
	record Pose(Matrix4f hand, Matrix4f item, Quaternionf armRotation, boolean slim) {
		/** Where the item is drawn from, in the arm's frame at the hand. */
		Vector3f itemInArm() {
			Vector3f fromHand = this.item.getTranslation(new Vector3f()).sub(this.hand.getTranslation(new Vector3f()));
			return this.hand.get3x3(new Matrix3f()).invert().transform(fromHand);
		}

		/** The whole pose the item is drawn from, in the hand's frame. */
		Matrix4f itemFromHand() {
			return new Matrix4f(this.hand).invert().mul(this.item);
		}

		/** How far the arm is turned around each axis, in radians, as its model part holds it. */
		Vector3f armTurn() {
			return this.armRotation.getEulerAnglesZYX(new Vector3f());
		}

		/** A vector in the model's space, before the arm's rotation, in the arm's frame. */
		Vector3f inArm(final Vector3f modelVector) {
			return new Quaternionf(this.armRotation).conjugate().transform(new Vector3f(modelVector));
		}
	}

	public static void hand(final ArmedEntityRenderState state, final HumanoidArm arm, final Matrix4fc pose,
			final Object parentModel) {
		if (state instanceof AvatarRenderState avatar && arm == HumanoidArm.RIGHT && parentModel instanceof HumanoidModel<?> model) {
			ModelPart part = model.getArm(arm);
			boolean slim = model instanceof PlayerModel && ((PlayerModelAccessor) model).version$isSlim();
			HANDS.put(avatar.id, new Hand(new Matrix4f(pose), new Quaternionf().rotationZYX(part.zRot, part.yRot, part.xRot),
					slim));
		}
	}

	public static void item(final ArmedEntityRenderState state, final HumanoidArm arm, final Matrix4fc pose) {
		if (state instanceof AvatarRenderState avatar && arm == HumanoidArm.RIGHT) {
			Hand hand = HANDS.remove(avatar.id);
			if (hand != null) {
				POSES.put(avatar.id, new Pose(hand.pose(), new Matrix4f(pose), hand.armRotation(), hand.slim()));
			}
		}
	}

	/** Forgets every pose, so that the next ones are from frames drawn afterwards. */
	static void clear() {
		HANDS.clear();
		POSES.clear();
	}

	/** The last pose of the avatar with network id {@code id}, or null if none was drawn since {@link #clear()}. */
	static @Nullable Pose of(final int id) {
		return POSES.get(id);
	}
}
