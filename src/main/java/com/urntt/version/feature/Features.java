package com.urntt.version.feature;

import java.util.List;
import java.util.Optional;

/**
 * Every feature the mod offers. This list is the single source of the features: the settings, the screen, the
 * network sync, the command, and the tests all read it. {@code docs/behavior.md} records how each one behaves in each
 * version and where that behavior lives in the game's code.
 */
public final class Features {
	/**
	 * When a small velocity counts as zero: each axis below 0.005 in 1.8.9, a horizontal speed below 0.003 now. It sets
	 * the highest jump (1.24919 blocks in 1.8.9, 1.25220 now) and how far the player slides after letting go.
	 */
	public static final Feature VELOCITY_CUTOFF = Feature.of("velocity_cutoff", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * The order in which a player's movement is resolved against blocks: always Y, X, Z in 1.8.9; Y and then the larger
	 * horizontal axis first now. It decides where a player ends up after moving diagonally into a corner.
	 */
	public static final Feature COLLISION_ORDER = Feature.of("collision_order", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How a player steps up: 1.8.9 raised the whole box from where it was before the move by the step height, which
	 * lets a player who lands next to a full block step onto it; now the tops of nearby blocks are tried from the
	 * position after the vertical collision.
	 */
	public static final Feature STEP_UP = Feature.of("step_up", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How sneaking keeps a player on an edge: 1.8.9 only checked on the ground, with the whole box lowered by one block;
	 * now a thin layer below the feet is checked down to the step height, also just after leaving the ground.
	 */
	public static final Feature SNEAK_EDGE = Feature.of("sneak_edge", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * The block whose friction slows a player on the ground: in 1.8.9 the one under the player's center, now the one
	 * that actually supports the player's box.
	 */
	public static final Feature MOVEMENT_BLOCK = Feature.of("movement_block", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/** Whether holding jump climbs a ladder: only pressing into it climbed in 1.8.9; now jumping does too. */
	public static final Feature LADDER_JUMP = Feature.of("ladder_jump", Category.MOVEMENT, Kind.CLIENT_FEEL);

	/**
	 * How far the player moves before the client tells the server: 0.03 blocks in 1.8.9, 0.0002 now (or after 20 ticks
	 * in both).
	 */
	public static final Feature POSITION_PACKETS = Feature.of("position_packets", Category.MOVEMENT, Kind.CLIENT_FEEL);

	public static final List<Feature> ALL = List.of(VELOCITY_CUTOFF, COLLISION_ORDER, STEP_UP, SNEAK_EDGE, MOVEMENT_BLOCK,
			LADDER_JUMP, POSITION_PACKETS);

	private Features() {
	}

	public static Optional<Feature> byId(final String id) {
		return ALL.stream().filter(feature -> feature.id().equals(id)).findFirst();
	}
}
