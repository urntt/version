package com.urntt.version.client.camera;

/**
 * The local player's camera pitch from 1.8.9's view bobbing ({@code PlayerEntity.tickMovement}): while in the air it
 * moves 80 percent of the way each tick towards {@code atan(-vy * 0.2) * 15} degrees, where {@code vy} is the vertical
 * speed after the tick's movement, and towards 0 on the ground. {@code LocalPlayerCameraMixin} keeps it on every
 * tick, whatever the setting, so switching the feature on in mid-air starts from the right value.
 */
public interface CameraPitchHolder {
	/** The pitch between the last two ticks, in degrees. */
	float version$cameraPitch(float partialTicks);
}
