package com.urntt.version.movement;

import com.google.common.collect.ImmutableList;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Minecraft 1.8.9's and 1.7.10's collision and edge rules for players, rebuilt on the current game's collision shapes.
 * The algorithms follow their {@code Entity.move} (see {@code docs/behavior.md}); the colliders come from the current
 * game, so blocks keep their current shapes unless another feature changes them.
 */
public final class LegacyMovement {
	/** 1.8.9's axis order: always Y, then X, then Z. */
	public static final ImmutableList<Direction.Axis> FIXED_ORDER = ImmutableList.of(Direction.Axis.Y, Direction.Axis.X, Direction.Axis.Z);

	/** How much lower than now 1.7.10's players could step: 0.5 blocks instead of 0.6. */
	private static final double LOWER_STEP_1_7_10 = 0.1;
	/** How far 1.8.9 lowered the box to look for ground while sneaking at an edge, in blocks. */
	private static final double EDGE_PROBE_DEPTH = 1.0;
	/** The step by which 1.8.9 shortened a sneaking player's movement towards an edge, in blocks. */
	private static final double EDGE_STEP = 0.05;

	/**
	 * Set while the current game's collision runs for a player whose collision order follows 1.8.9. Client and
	 * integrated server move players on different threads, so each thread has its own value.
	 */
	private static final ThreadLocal<Boolean> USE_FIXED_ORDER = ThreadLocal.withInitial(() -> false);

	private LegacyMovement() {
	}

	/** Whether the collision running on this thread uses 1.8.9's axis order. */
	public static boolean usesFixedOrder() {
		return USE_FIXED_ORDER.get();
	}

	/** Runs {@code collision} with 1.8.9's axis order on this thread. */
	public static Vec3 withFixedOrder(final java.util.function.Supplier<Vec3> collision) {
		boolean before = USE_FIXED_ORDER.get();
		USE_FIXED_ORDER.set(true);
		try {
			return collision.get();
		} finally {
			USE_FIXED_ORDER.set(before);
		}
	}

	/**
	 * 1.8.9's collision with stepping. The movement is resolved against the colliders along each axis; if a player who
	 * is or lands on the ground is stopped horizontally, the box goes back to where it was before the move, is raised
	 * by the full step height (once checked against the box stretched along the horizontal movement, once against the
	 * box itself), moved horizontally, and lowered again. The farther of the two wins, and the plain move wins if it got
	 * at least as far.
	 *
	 * @param fixedOrder whether the axes follow 1.8.9's order (Y, X, Z) instead of the current one
	 * @return the movement after collisions
	 */
	public static Vec3 collide(final Entity entity, final Vec3 movement, final boolean fixedOrder) {
		if (movement.lengthSqr() == 0.0) {
			return movement;
		}
		AABB start = entity.getBoundingBox();
		List<VoxelShape> colliders = Entity.collectAllColliders(entity, entity.level(), start.expandTowards(movement));
		Vec3 plain = resolve(movement, start, colliders, fixedOrder);

		boolean grounded = entity.onGround() || movement.y != plain.y && movement.y < 0.0;
		double stepHeight = entity.maxUpStep();
		if (stepHeight <= 0.0 || !grounded || (movement.x == plain.x && movement.z == plain.z)) {
			return plain;
		}

		Vec3 horizontal = new Vec3(movement.x, 0.0, movement.z);
		List<VoxelShape> stepColliders = Entity.collectAllColliders(entity, entity.level(),
				start.expandTowards(movement.x, stepHeight, movement.z));

		// Raised as far as the box stretched along the movement allows, then moved horizontally.
		double stretchedRise = Shapes.collide(Direction.Axis.Y, start.expandTowards(movement.x, 0.0, movement.z),
				stepColliders, stepHeight);
		Vec3 stretched = resolve(horizontal, start.move(0.0, stretchedRise, 0.0), stepColliders, fixedOrder);
		// Raised as far as the box itself allows, then moved horizontally.
		double plainRise = Shapes.collide(Direction.Axis.Y, start, stepColliders, stepHeight);
		Vec3 raised = resolve(horizontal, start.move(0.0, plainRise, 0.0), stepColliders, fixedOrder);

		double rise;
		Vec3 stepped;
		if (stretched.horizontalDistanceSqr() > raised.horizontalDistanceSqr()) {
			rise = stretchedRise;
			stepped = stretched;
		} else {
			rise = plainRise;
			stepped = raised;
		}
		AABB afterStep = start.move(stepped.x, rise, stepped.z);
		double down = Shapes.collide(Direction.Axis.Y, afterStep, stepColliders, -rise);
		if (plain.horizontalDistanceSqr() >= stepped.horizontalDistanceSqr()) {
			return plain;
		}
		return new Vec3(stepped.x, rise + down, stepped.z);
	}

	/**
	 * 1.7.10's collision with stepping: like {@link #collide}, but by 0.5 blocks instead of 0.6, raising only the box
	 * itself, and lowering it again by the whole step height, however far it was raised.
	 */
	public static Vec3 collide1710(final Entity entity, final Vec3 movement, final boolean fixedOrder) {
		if (movement.lengthSqr() == 0.0) {
			return movement;
		}
		AABB start = entity.getBoundingBox();
		Vec3 plain = resolve(movement, start,
				Entity.collectAllColliders(entity, entity.level(), start.expandTowards(movement)), fixedOrder);
		boolean grounded = entity.onGround() || movement.y != plain.y && movement.y < 0.0;
		double stepHeight = entity.maxUpStep() - LOWER_STEP_1_7_10;
		if (stepHeight <= 0.0 || !grounded || movement.x == plain.x && movement.z == plain.z) {
			return plain;
		}
		List<VoxelShape> colliders = Entity.collectAllColliders(entity, entity.level(),
				start.expandTowards(movement.x, stepHeight, movement.z));
		double rise = Shapes.collide(Direction.Axis.Y, start, colliders, stepHeight);
		Vec3 stepped = resolve(new Vec3(movement.x, 0.0, movement.z), start.move(0.0, rise, 0.0), colliders, fixedOrder);
		if (plain.horizontalDistanceSqr() >= stepped.horizontalDistanceSqr()) {
			return plain;
		}
		double down = Shapes.collide(Direction.Axis.Y, start.move(stepped.x, rise, stepped.z), colliders, -stepHeight);
		return new Vec3(stepped.x, rise + down, stepped.z);
	}

	/** Resolves {@code movement} along each axis in turn, each one starting where the previous one ended. */
	private static Vec3 resolve(final Vec3 movement, final AABB box, final List<VoxelShape> colliders, final boolean fixedOrder) {
		Vec3 resolved = Vec3.ZERO;
		for (Direction.Axis axis : fixedOrder ? FIXED_ORDER : Direction.axisStepOrder(movement)) {
			double distance = movement.get(axis);
			if (distance != 0.0) {
				resolved = resolved.with(axis, Shapes.collide(axis, box.move(resolved), colliders, distance));
			}
		}
		return resolved;
	}

	/**
	 * 1.8.9's edge rule for a sneaking player on the ground: while the whole box, moved horizontally and lowered by one
	 * block, touches nothing, the horizontal movement shrinks in steps of 0.05 blocks, first along X, then along Z, then
	 * along both. It applied on the ground whatever the vertical movement, so it also held a player who jumped while
	 * sneaking at an edge.
	 */
	public static Vec3 backOffFromEdge(final Entity entity, final Vec3 delta) {
		double x = delta.x;
		double z = delta.z;
		AABB box = entity.getBoundingBox();
		while (x != 0.0 && entity.level().noCollision(entity, box.move(x, -EDGE_PROBE_DEPTH, 0.0))) {
			x = shorten(x);
		}
		while (z != 0.0 && entity.level().noCollision(entity, box.move(0.0, -EDGE_PROBE_DEPTH, z))) {
			z = shorten(z);
		}
		while (x != 0.0 && z != 0.0 && entity.level().noCollision(entity, box.move(x, -EDGE_PROBE_DEPTH, z))) {
			x = shorten(x);
			z = shorten(z);
		}
		return new Vec3(x, delta.y, z);
	}

	private static double shorten(final double distance) {
		if (distance < EDGE_STEP && distance >= -EDGE_STEP) {
			return 0.0;
		}
		return distance > 0.0 ? distance - EDGE_STEP : distance + EDGE_STEP;
	}
}
