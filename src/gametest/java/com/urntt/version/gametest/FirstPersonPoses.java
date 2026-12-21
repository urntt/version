package com.urntt.version.gametest;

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
	 */
	record Pose(float swing, boolean using, Matrix3f rotation, Vector3f origin) {
		/** The angle in radians of the rotation from {@code other}'s pose to this one. */
		double angleFrom(final Pose other) {
			Matrix3f relative = new Matrix3f(this.rotation).mul(new Matrix3f(other.rotation).transpose());
			return Math.acos(Math.clamp((relative.m00() + relative.m11() + relative.m22() - 1.0) / 2.0, -1.0, 1.0));
		}
	}

	public static void record(final float swing, final boolean using, final Matrix4fc pose) {
		Matrix3f rotation = pose.get3x3(new Matrix3f());
		POSES.add(new Pose(swing, using, rotation.scale(1.0F / rotation.getScale(new Vector3f()).x()),
				pose.getTranslation(new Vector3f())));
	}

	static void clear() {
		POSES.clear();
	}

	/** The poses recorded since {@link #clear()}, oldest first. */
	static List<Pose> poses() {
		return List.copyOf(POSES);
	}
}
