package com.urntt.version.gametest;

import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** What the test-only block entity recorders see while spawners and beacons are drawn. */
public final class BlockEntityPoses {
	private static @Nullable Matrix4f spawnerBlock;
	private static final ConcurrentLinkedQueue<Mob> MOBS = new ConcurrentLinkedQueue<>();
	private static final ConcurrentLinkedQueue<Beam> BEAMS = new ConcurrentLinkedQueue<>();
	private static @Nullable Beam pendingBeam;

	private BlockEntityPoses() {
	}

	/**
	 * A spawner's mob: where it is drawn from and at what scale, in the spawner's own frame.
	 *
	 * @param origin the mob's origin relative to the spawner block's corner
	 * @param scale the scale it is drawn at
	 */
	record Mob(Vector3f origin, float scale) {
	}

	/**
	 * One section of a beacon beam, as the beam's code received it, and the turn of its inner beam.
	 *
	 * @param scale the scale of the texture along the beam, not of its width
	 * @param turn the inner beam's turn around the vertical axis, in degrees
	 */
	record Beam(float animationTime, long gameTime, float scale, float solidRadius, float glowRadius, int beamStart,
			int height, float turn) {
	}

	public static void spawnerStarted(final Matrix4fc pose) {
		spawnerBlock = new Matrix4f(pose);
	}

	public static void spawnerEnded() {
		spawnerBlock = null;
	}

	public static void entityDrawn(final Matrix4fc pose) {
		if (spawnerBlock != null) {
			Matrix4f local = new Matrix4f(spawnerBlock).invert().mul(pose);
			MOBS.add(new Mob(local.getTranslation(new Vector3f()), local.getScale(new Vector3f()).x()));
		}
	}

	public static void beamStarted(final float animationTime, final long gameTime, final float scale, final float solidRadius,
			final float glowRadius, final int beamStart, final int height) {
		pendingBeam = new Beam(animationTime, gameTime, scale, solidRadius, glowRadius, beamStart, height, Float.NaN);
	}

	/** The poses right before and after the inner beam's turn. */
	public static void beamTurned(final Matrix4fc before, final Matrix4fc after) {
		Beam beam = pendingBeam;
		if (beam != null) {
			Matrix4f turn = new Matrix4f(before).invert().mul(after);
			// A turn around Y by an angle a takes the X axis to (cos a, 0, -sin a).
			float degrees = (float) Math.toDegrees(Math.atan2(-turn.m02(), turn.m00()));
			BEAMS.add(new Beam(beam.animationTime(), beam.gameTime(), beam.scale(), beam.solidRadius(), beam.glowRadius(),
					beam.beamStart(), beam.height(), degrees));
			pendingBeam = null;
		}
	}

	static void clear() {
		MOBS.clear();
		BEAMS.clear();
	}

	static List<Mob> mobs() {
		return List.copyOf(MOBS);
	}

	static List<Beam> beams() {
		return List.copyOf(BEAMS);
	}
}
