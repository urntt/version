package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

/** The poses the test-only {@code FirstPersonItemRecorderMixin} records for the first-person main hand's item. */
public final class FirstPersonPoses {
	private static final ConcurrentLinkedQueue<Pose> POSES = new ConcurrentLinkedQueue<>();

	private FirstPersonPoses() {
	}

	/**
	 * One frame's pose of the main hand's item.
	 *
	 * @param swing the swing's progress the frame was drawn at, from 0 to 1
	 * @param using whether the player was using an item
	 * @param rotation the rotation of the pose the item is drawn from, before its own transform, without its scale
	 * @param origin where that pose starts, in the hand's view
	 * @param stretched the turn, scale, and stretch of that pose, without where it starts
	 */
	record Pose(float swing, boolean using, Matrix3f rotation, Vector3f origin, Matrix3f stretched) {
		/** The angle in radians of the rotation from {@code other}'s pose to this one. */
		double angleFrom(final Pose other) {
			Matrix3f relative = new Matrix3f(this.rotation).mul(new Matrix3f(other.rotation).transpose());
			return Math.acos(Math.clamp((relative.m00() + relative.m11() + relative.m22() - 1.0) / 2.0, -1.0, 1.0));
		}
	}

	public static void record(final float swing, final boolean using, final Matrix4fc pose) {
		Matrix3f rotation = pose.get3x3(new Matrix3f());
		POSES.add(new Pose(swing, using, rotation.scale(1.0F / rotation.getScale(new Vector3f()).x()),
				pose.getTranslation(new Vector3f()), pose.get3x3(new Matrix3f())));
	}

	static void clear() {
		POSES.clear();
	}

	/** The poses recorded since {@link #clear()}, oldest first. */
	static List<Pose> poses() {
		return List.copyOf(POSES);
	}

	/** The last pose of the item in use before the arm first swings, when it has been raised fully. */
	static Pose rest(final List<Pose> poses) {
		Pose rest = null;
		for (Pose pose : poses) {
			if (pose.swing() > 0.0F) {
				break;
			}
			if (pose.using()) {
				rest = pose;
			}
		}
		check(rest != null, "the item should have been drawn in use before the arm swung");
		return rest;
	}

	/** The poses of the item in use in the middle of a swing. */
	static List<Pose> swinging(final List<Pose> poses) {
		return poses.stream().filter(pose -> pose.using() && pose.swing() > 0.05F && pose.swing() < 0.95F).toList();
	}

	/** The largest turn in radians of the item in use during a swing, from its pose at rest. */
	static double largestTurn(final List<Pose> poses) {
		Pose rest = rest(poses);
		return swinging(poses).stream().mapToDouble(pose -> pose.angleFrom(rest)).max().orElse(0.0);
	}
}
