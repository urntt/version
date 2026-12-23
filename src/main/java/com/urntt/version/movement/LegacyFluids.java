package com.urntt.version.movement;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.mixin.movement.EntityFluidInteractionAccessor;
import com.urntt.version.mixin.movement.FluidTrackerAccessor;
import java.util.function.BooleanSupplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityFluidInteraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * Minecraft 1.8.9's rule for which water and lava a player is in ({@link Features#FLUID_BOX}). See
 * {@code docs/behavior.md}.
 *
 * <p>1.8.9 counted a fluid block when its block space was in the range of a smaller box, whatever the fluid's height:
 * for water the box shrunk by 0.4 at the top and bottom and by 0.001 on every side ({@code Entity.checkWaterState}),
 * for lava the box shrunk by 0.4 at the top and bottom and by 0.1 at the sides ({@code Entity.isInLava}). Whether the
 * eyes were in a fluid was a separate check of the block at the eyes. The current game goes through the blocks of
 * the whole box and counts a fluid block that reaches above the box's bottom, and checks the eyes only in the blocks
 * it counts. While a player follows 1.8.9's rule, the current game's pass counts the water and lava blocks 1.8.9
 * counted instead ({@link #comparedBottom}), and then {@link #afterUpdate} adds what 1.8.9 had and that pass does not:
 * a fluid counted below the feet, and the eyes in a fluid block that is not counted.
 */
public final class LegacyFluids {
	/** How much 1.8.9 shrank the box at the top and bottom to look for water: 0.4, and 0.001 more on every side. */
	private static final double WATER_VERTICAL_INSET = 0.4 + 0.001;
	private static final double WATER_SIDE_INSET = 0.001;
	/** How much 1.8.9 shrank the box to look for lava, at the top and bottom and at the sides. */
	private static final double LAVA_VERTICAL_INSET = 0.4;
	private static final double LAVA_SIDE_INSET = 0.1;
	/**
	 * The height given to a fluid that 1.8.9 counts but that does not reach above the player's feet, so that the current
	 * game counts the player as in it ({@code height > 0}).
	 */
	private static final double LEAST_HEIGHT = 1.0E-7;
	private static final Holder<Fluid> WATER_TYPE = Fluids.WATER.defaultFluidState().typeHolder();

	/** The block ranges of the fluid update running on this thread, while it follows 1.8.9's rule. */
	private static final ThreadLocal<@Nullable Ranges> ACTIVE = new ThreadLocal<>();

	private LegacyFluids() {
	}

	/** The blocks 1.8.9 looked at for water and for lava, inclusive. */
	private record Ranges(Range water, Range lava) {
	}

	private record Range(int minX, int minY, int minZ, int maxX, int maxY, int maxZ) {
		/** 1.8.9's block range of {@code area}: from the block of its minimum to the block below its maximum plus one. */
		static Range of(final AABB area) {
			return new Range(Mth.floor(area.minX), Mth.floor(area.minY), Mth.floor(area.minZ),
					Mth.floor(area.maxX + 1.0) - 1, Mth.floor(area.maxY + 1.0) - 1, Mth.floor(area.maxZ + 1.0) - 1);
		}

		boolean contains(final BlockPos pos) {
			return pos.getX() >= this.minX && pos.getX() <= this.maxX && pos.getY() >= this.minY && pos.getY() <= this.maxY
					&& pos.getZ() >= this.minZ && pos.getZ() <= this.maxZ;
		}
	}

	/**
	 * Whether {@code player}'s fluids follow 1.8.9's rule: the local player on the client, and players on the server,
	 * each with its side's version. Players riding something are left to their vehicle, which can change their fluid
	 * box (boats), as in the current game.
	 */
	public static boolean appliesTo(final Player player) {
		return (player.isLocalPlayer() || !player.level().isClientSide()) && !player.isPassenger()
				&& VersionRules.is(Features.FLUID_BOX, GameVersion.V1_8_9, player);
	}

	/** Runs {@code update}, the current game's pass over {@code player}'s fluids, with 1.8.9's rule. */
	public static boolean update(final Player player, final BooleanSupplier update) {
		AABB box = player.getBoundingBox();
		ACTIVE.set(new Ranges(waterRange(box),
				Range.of(box.inflate(-LAVA_SIDE_INSET, -LAVA_VERTICAL_INSET, -LAVA_SIDE_INSET))));
		try {
			return update.getAsBoolean();
		} finally {
			ACTIVE.remove();
		}
	}

	/**
	 * The bottom the current game compares a fluid block's top with ({@code !(fluidTop < box.minY)}), changed while 1.8.9's
	 * rule applies so that a water or lava block counts exactly when 1.8.9 counted it.
	 */
	public static double comparedBottom(final double bottom, final FluidState state, final BlockPos pos) {
		Ranges ranges = ACTIVE.get();
		if (ranges == null) {
			return bottom;
		}
		Range range = state.getType() == Fluids.WATER ? ranges.water() : state.getType() == Fluids.LAVA ? ranges.lava() : null;
		if (range == null) {
			return bottom;
		}
		return range.contains(pos) ? Double.NEGATIVE_INFINITY : Double.POSITIVE_INFINITY;
	}

	/**
	 * Completes the trackers after the current game's pass with 1.8.9's rule: a fluid counted only below the feet gets
	 * a height just above 0, so that the player is in it, and the eyes are in the fluid of the block at the eyes,
	 * whether or not that block was counted.
	 */
	public static void afterUpdate(final Player player, final EntityFluidInteraction interaction) {
		EntityFluidInteractionAccessor fluids = (EntityFluidInteractionAccessor) interaction;
		for (Object tracker : fluids.version$trackers()) {
			FluidTrackerAccessor accessor = (FluidTrackerAccessor) tracker;
			if (accessor.version$pos() != null && accessor.version$height() <= 0.0) {
				accessor.version$setHeight(LEAST_HEIGHT);
			}
		}
		Fluid atEyes = fluidAtEyes(player);
		if (atEyes != null) {
			FluidTrackerAccessor tracker = find(fluids, atEyes);
			if (tracker == null) {
				// The one public way to add a tracker; it also marks the fluid as passed through, which is undone.
				interaction.visitedFluidDuringMovement(atEyes);
				tracker = find(fluids, atEyes);
				tracker.version$setTouchedWhileMoving(false);
			}
			tracker.version$setEyesInside(true);
		}
	}

	/**
	 * Whether water takes away {@code player}'s fall as in 1.8.9 ({@link Features#WATER_FALL}), once a move ended: the
	 * player is in water since the tick started, or the move ended in it. 1.8.9 looked for the latter in its own box.
	 */
	public static boolean endsFall(final Player player) {
		return player.isInWater() || waterAt(player);
	}

	private static boolean waterAt(final Player player) {
		Range range = waterRange(player.getBoundingBox());
		return BlockPos.betweenClosedStream(range.minX(), range.minY(), range.minZ(), range.maxX(), range.maxY(), range.maxZ())
				.anyMatch(pos -> player.level().getFluidState(pos).getType() == Fluids.WATER);
	}

	private static Range waterRange(final AABB box) {
		return Range.of(box.inflate(-WATER_SIDE_INSET, -WATER_VERTICAL_INSET, -WATER_SIDE_INSET));
	}

	/**
	 * The fall distance multiplier of the fluids an entity is in: the smallest of theirs, as the current game takes it,
	 * but without water, which {@link #endsFall} decides about, and without fluids the last move only passed through.
	 */
	public static float fallDistanceMultiplierWithoutWater(final EntityFluidInteraction interaction) {
		float multiplier = 1.0F;
		for (Object tracker : ((EntityFluidInteractionAccessor) interaction).version$trackers()) {
			FluidTrackerAccessor accessor = (FluidTrackerAccessor) tracker;
			if (accessor.version$height() > 0.0 && !accessor.version$fluidType().equals(WATER_TYPE)) {
				multiplier = Math.min(multiplier, accessor.version$fluidType().value().getFallDistanceMultiplier());
			}
		}
		return multiplier;
	}

	/** The water or lava the eyes are in, checked as the current game does for a block it counts. */
	private static @Nullable Fluid fluidAtEyes(final Player player) {
		Level level = player.level();
		double eyes = player.getEyeY();
		BlockPos pos = BlockPos.containing(player.getX(), eyes, player.getZ());
		for (int below = 0; below <= (eyes == pos.getY() ? 1 : 0); below++) {
			BlockPos block = pos.below(below);
			FluidState state = level.getFluidState(block);
			Fluid type = state.getType();
			if ((type == Fluids.WATER || type == Fluids.LAVA) && eyes <= block.getY() + state.getHeightForCamera(level, block)) {
				return type;
			}
		}
		return null;
	}

	private static @Nullable FluidTrackerAccessor find(final EntityFluidInteractionAccessor fluids, final Fluid fluid) {
		Holder<Fluid> type = fluid.defaultFluidState().typeHolder();
		for (Object tracker : fluids.version$trackers()) {
			FluidTrackerAccessor accessor = (FluidTrackerAccessor) tracker;
			if (accessor.version$fluidType().equals(type)) {
				return accessor;
			}
		}
		return null;
	}
}
