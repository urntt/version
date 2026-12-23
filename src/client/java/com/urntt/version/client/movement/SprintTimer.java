package com.urntt.version.client.movement;

/** How long the local player may keep sprinting in the older versions; every start of a sprint sets it to {@link #LIMIT}. */
public interface SprintTimer {
	/** Half a minute, in ticks. */
	int LIMIT = 600;

	/** The ticks until the sprint ends, or 0 without one. */
	int version$sprintTicksLeft();

	void version$setSprintTicksLeft(int ticks);
}
