package com.urntt.version.block;

import com.urntt.version.feature.Features;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.PumpkinBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jspecify.annotations.Nullable;

/** What 1.8.9 places instead of what the current release does, for all features about where blocks go. */
public final class LegacyPlacing {
	private LegacyPlacing() {
	}

	/** Returns what to place instead of {@code state}, or {@code null} if 1.8.9 places nothing there. */
	public static @Nullable BlockState adjust(final BlockPlaceContext context, final BlockState state) {
		Level level = context.getLevel();
		Block block = state.getBlock();
		if (LegacySupports.isOlder(level, Features.FREE_PLACING) && !isHeld(context, state)) {
			return null;
		}
		BlockState adjusted = state;
		if ((block instanceof ButtonBlock || block instanceof LeverBlock || block instanceof TripWireHookBlock)
				&& LegacySupports.isOlder(level, Features.ATTACHING)) {
			adjusted = attach(context, state);
		} else if (block instanceof TrapDoorBlock && LegacySupports.isOlder(level, Features.FREE_TRAPDOOR)) {
			adjusted = hang(context, state);
		} else if (block instanceof ChestBlock chest && LegacySupports.isOlder(level, Features.CHEST_PAIRS)) {
			adjusted = pair(context, chest, state);
		}
		if (adjusted != null && adjusted.getValueOrElse(BlockStateProperties.WATERLOGGED, false) && LegacyWater.isDry(level, block)) {
			adjusted = adjusted.setValue(BlockStateProperties.WATERLOGGED, false);
		}
		boolean fits = adjusted == null || adjusted == state
				|| level.isUnobstructed(adjusted, context.getClickedPos(), CollisionContext.placementContext(context.getPlayer()));
		return fits ? adjusted : null;
	}

	/** {@link Features#FREE_PLACING}: what 1.8.9 asks of the blocks below, and of the clicked side. */
	private static boolean isHeld(final BlockPlaceContext context, final BlockState state) {
		Level level = context.getLevel();
		BlockPos below = context.getClickedPos().below();
		boolean isOnTop = context.getClickedFace() == Direction.UP;
		return switch (state.getBlock()) {
			case FenceGateBlock gate -> level.getBlockState(below).isSolid();
			case CarvedPumpkinBlock pumpkin -> LegacySupports.holdsOnTop(level, below);
			case PumpkinBlock pumpkin -> LegacySupports.holdsOnTop(level, below);
			case FlowerPotBlock pot -> LegacySupports.holdsOnTop(level, below);
			case AbstractBedBlock bed -> isOnTop && LegacySupports.holdsOnTop(level, below)
					&& LegacySupports.holdsOnTop(level, below.relative(state.getValue(HorizontalDirectionalBlock.FACING)));
			case DoorBlock door -> isOnTop;
			default -> true;
		};
	}

	/** {@link Features#ATTACHING}: buttons, levers, and tripwire hooks only go to the clicked side, and to no other one that would hold them. */
	private static @Nullable BlockState attach(final BlockPlaceContext context, final BlockState state) {
		Direction side = context.getClickedFace();
		BlockState attached = state;
		if (state.getBlock() instanceof FaceAttachedHorizontalDirectionalBlock) {
			boolean isAtWall = side.getAxis().isHorizontal();
			attached = state.setValue(BlockStateProperties.ATTACH_FACE, isAtWall ? AttachFace.WALL : side == Direction.UP ? AttachFace.FLOOR : AttachFace.CEILING)
					.setValue(BlockStateProperties.HORIZONTAL_FACING, isAtWall ? side : context.getHorizontalDirection());
		} else if (side.getAxis().isVertical()) {
			return null;
		} else {
			attached = state.setValue(BlockStateProperties.HORIZONTAL_FACING, side);
		}
		return attached.canSurvive(context.getLevel(), context.getClickedPos()) ? attached : null;
	}

	/** {@link Features#FREE_TRAPDOOR}: only at the clicked side of a block that holds them, and always closed. */
	private static @Nullable BlockState hang(final BlockPlaceContext context, final BlockState state) {
		Direction side = context.getClickedFace();
		BlockPos pos = context.getClickedPos();
		if (side.getAxis().isVertical() || !LegacySupports.holdsTrapdoor(context.getLevel(), pos.relative(side.getOpposite()))) {
			return null;
		}
		Half half = context.getClickLocation().y - pos.getY() > 0.5 ? Half.TOP : Half.BOTTOM;
		return state.setValue(TrapDoorBlock.FACING, side).setValue(TrapDoorBlock.HALF, half).setValue(TrapDoorBlock.OPEN, false).setValue(TrapDoorBlock.POWERED, false);
	}

	/** {@link Features#CHEST_PAIRS}: a chest always goes together with one next to it, and there is no place for one next to a pair. */
	private static @Nullable BlockState pair(final BlockPlaceContext context, final ChestBlock chest, final BlockState state) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction toOther = neighbor(level, chest, pos, null);
		Direction towardsPlayer = context.getHorizontalDirection().getOpposite();
		if (toOther == null) {
			return state.setValue(ChestBlock.TYPE, ChestType.SINGLE).setValue(ChestBlock.FACING, towardsPlayer);
		}
		BlockPos otherPos = pos.relative(toOther);
		if (neighbor(level, chest, pos, toOther) != null || neighbor(level, chest, otherPos, toOther.getOpposite()) != null) {
			return null;
		}
		Direction facing = towardsPlayer.getAxis() == toOther.getAxis() ? facingAcross(level, pos, otherPos, toOther) : towardsPlayer;
		return state.setValue(ChestBlock.FACING, facing).setValue(ChestBlock.TYPE, facing.getClockWise() == toOther ? ChestType.LEFT : ChestType.RIGHT);
	}

	/** Returns the direction of a chest next to {@code pos} that {@code chest} goes together with, other than {@code known}. */
	private static @Nullable Direction neighbor(final Level level, final ChestBlock chest, final BlockPos pos, final @Nullable Direction known) {
		for (Direction direction : Direction.Plane.HORIZONTAL) {
			if (direction != known && chest.chestCanConnectTo(level.getBlockState(pos.relative(direction)))) {
				return direction;
			}
		}
		return null;
	}

	/** Returns where a pair looks whose player looks along it: to the south or the east, unless the other chest or blocks in front say otherwise. */
	private static Direction facingAcross(final Level level, final BlockPos pos, final BlockPos otherPos, final Direction toOther) {
		Direction usual = toOther.getAxis() == Direction.Axis.X ? Direction.SOUTH : Direction.EAST;
		Direction opposite = usual.getOpposite();
		boolean isUsualBlocked = isBlocked(level, pos, otherPos, usual);
		boolean isOppositeBlocked = isBlocked(level, pos, otherPos, opposite);
		if (isUsualBlocked != isOppositeBlocked) {
			return isUsualBlocked ? opposite : usual;
		}
		return level.getBlockState(otherPos).getValue(ChestBlock.FACING) == opposite ? opposite : usual;
	}

	private static boolean isBlocked(final Level level, final BlockPos pos, final BlockPos otherPos, final Direction side) {
		return level.getBlockState(pos.relative(side)).isSolidRender() || level.getBlockState(otherPos.relative(side)).isSolidRender();
	}

	/** Turns the other half of a pair that is about to be placed, so that the two go together. */
	public static void turnOtherHalf(final BlockPlaceContext context, final BlockState state) {
		Level level = context.getLevel();
		if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
				|| !LegacySupports.isOlder(level, Features.CHEST_PAIRS)) {
			return;
		}
		BlockPos otherPos = ChestBlock.getConnectedBlockPos(context.getClickedPos(), state);
		BlockState other = level.getBlockState(otherPos);
		if (other.getBlock() instanceof ChestBlock && other.getValue(ChestBlock.FACING) != state.getValue(ChestBlock.FACING)) {
			level.setBlock(otherPos, other.setValue(ChestBlock.FACING, state.getValue(ChestBlock.FACING)), Block.UPDATE_ALL_IMMEDIATE);
		}
	}
}
