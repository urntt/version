package com.urntt.version.client.camera;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;

/**
 * Minecraft 1.8.9's cinematic camera ({@link Features#CINEMATIC_CAMERA}). See {@code docs/behavior.md}.
 *
 * <p>Both versions add the mouse's turn up and let the view follow it by a share of what is left, limited so that it
 * speeds up gradually. 1.8.9 did this once per tick ({@code GameRenderer.tick}, {@code SmoothUtil}): the turn the
 * frames added up since the last tick set the rate for the coming tick, and each frame turned by that rate times the
 * part of the tick that passed since the frame before ({@code GameRenderer.render}). So the mouse only moved the view
 * from the next tick on. Vanilla does it every frame, by the frame's time ({@code MouseHandler.turnPlayer},
 * {@code SmoothDouble}). The arithmetic follows 1.8.9's, in floats. The client has one camera, so the state is kept
 * here.
 */
public final class LegacyCinematicCamera {
	/** The share of what is left that the view follows per tick, before the sensitivity. */
	private static final float SHARE_PER_TICK = 0.05F;
	/** How far the limit moves towards each tick's step. */
	private static final float LIMIT_FOLLOW = 0.5F;

	private static final Smoother X = new Smoother();
	private static final Smoother Y = new Smoother();
	/** The turn the frames added up since the last tick. */
	private static float pendingX;
	private static float pendingY;
	/** The turn per tick, spread over the frames. */
	private static float rateX;
	private static float rateY;
	/** The part of the tick that had passed at the last frame, and the part that passed since then. */
	private static float lastPartialTick;
	private static float frameStep;

	private LegacyCinematicCamera() {
	}

	/** Whether the cinematic camera is on and follows 1.8.9. */
	public static boolean applies(final Minecraft minecraft) {
		return minecraft.options.smoothCamera && VersionRules.clientIs(Features.CINEMATIC_CAMERA, GameVersion.V1_8_9);
	}

	/** Once per client tick: sets the rates for the coming tick, or forgets everything while it does not apply. */
	public static void tick(final Minecraft minecraft) {
		if (!applies(minecraft)) {
			X.clear();
			Y.clear();
			pendingX = 0.0F;
			pendingY = 0.0F;
			rateX = 0.0F;
			rateY = 0.0F;
			lastPartialTick = 0.0F;
			return;
		}
		float base = minecraft.options.sensitivity().get().floatValue() * 0.6F + 0.2F;
		float share = SHARE_PER_TICK * (base * base * base * 8.0F);
		rateX = X.next(pendingX, share);
		rateY = Y.next(pendingY, share);
		pendingX = 0.0F;
		pendingY = 0.0F;
		lastPartialTick = 0.0F;
	}

	/** At the start of a frame's turn: how much of the tick passed since the last frame. */
	public static void startFrame(final float partialTick) {
		frameStep = partialTick - lastPartialTick;
		lastPartialTick = partialTick;
	}

	/** Adds the frame's horizontal turn and returns how far the view turns in this frame. */
	public static double turnX(final double turn) {
		pendingX += (float) turn;
		return rateX * frameStep;
	}

	/** Adds the frame's vertical turn and returns how far the view turns in this frame. */
	public static double turnY(final double turn) {
		pendingY += (float) turn;
		return rateY * frameStep;
	}

	/** 1.8.9's {@code SmoothUtil}: follows the total by a share of what is left, limited to speed up gradually. */
	private static final class Smoother {
		private float total;
		private float followed;
		private float limit;

		float next(final float added, final float share) {
			this.total += added;
			float step = (this.total - this.followed) * share;
			this.limit += (step - this.limit) * LIMIT_FOLLOW;
			if (step > 0.0F && step > this.limit || step < 0.0F && step < this.limit) {
				step = this.limit;
			}
			this.followed += step;
			return step;
		}

		void clear() {
			this.total = 0.0F;
			this.followed = 0.0F;
			this.limit = 0.0F;
		}
	}
}
