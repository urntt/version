package com.urntt.version.block;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.BaseTorchBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.MangrovePropaguleBlock;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.RedstoneWallTorchBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.TripWireHookBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * Minecraft 1.8.9's outlines (1.7.10's were the same) of the blocks whose outline changed since while their collision
 * did not. See {@code docs/behavior.md}. Sizes are in sixteenths of a block, as the current game writes them.
 *
 * <p>Unlike {@link LegacyShapes}, these replace a shape only where the game aims at blocks or draws the outline, because
 * the current game also derives other shapes from {@code getShape}, such as the collision of stairs. Each outline was one
 * box in 1.8.9. A block that came later gets the outline of the kind of block it is, for example a flower.
 */
public final class LegacyOutlines {
	/** Every crop, whatever its age, and a flat box over the whole block for redstone wire. */
	private static final VoxelShape CROP = Block.column(16.0, 0.0, 4.0);
	private static final VoxelShape WIRE = Block.column(16.0, 0.0, 1.0);
	private static final VoxelShape FLOWER = Block.column(6.4, 0.0, 9.6);
	private static final VoxelShape MUSHROOM = Block.column(6.4, 0.0, 6.4);
	/** Saplings, short grass, ferns, and dead bushes. */
	private static final VoxelShape SMALL_PLANT = Block.column(12.8, 0.0, 12.8);
	private static final VoxelShape TORCH = Block.column(3.2, 0.0, 9.6);
	private static final VoxelShape RAIL_SLOPE = Block.column(16.0, 0.0, 10.0);
	private static final VoxelShape LEVER_ON_FLOOR = Block.column(8.0, 0.0, 9.6);
	private static final VoxelShape LEVER_ON_CEILING = Block.column(8.0, 6.4, 16.0);
	/** Levers and tripwire hooks on a wall, and torches on one, by the direction they face, away from the wall. */
	private static final Map<Direction, VoxelShape> ON_WALL = Shapes.rotateHorizontal(Block.boxZ(6.0, 3.2, 12.8, 10.0, 16.0));
	private static final Map<Direction, VoxelShape> TORCH_ON_WALL = Shapes.rotateHorizontal(Block.boxZ(4.8, 3.2, 12.8, 11.2, 16.0));
	/** Tripwire on the ground, in the air, and in the air between two hooks. */
	private static final VoxelShape TRIPWIRE_ON_GROUND = Block.column(16.0, 0.0, 1.5);
	private static final VoxelShape TRIPWIRE_IN_AIR = Block.column(16.0, 0.0, 8.0);
	private static final VoxelShape TRIPWIRE_ATTACHED = Block.column(16.0, 1.0, 2.5);

	/** Vines on the block's side in each direction, 1/16 thick. */
	private static final Map<Direction, VoxelShape> VINE = Shapes.rotateHorizontal(Block.boxZ(16.0, 0.0, 16.0, 0.0, 1.0));

	private LegacyOutlines() {
	}

	/**
	 * The shape a player aims at instead of {@code shape}, the current release's outline of {@code state}.
	 *
	 * @param versions the version each feature follows on the side the player aims on
	 */
	public static VoxelShape aimed(final BlockState state, final BlockGetter level, final BlockPos pos, final VoxelShape shape,
			final Function<Feature, GameVersion> versions) {
		Feature feature = feature(state.getBlock());
		if (feature == null || versions.apply(feature) == GameVersion.CURRENT) {
			return shape;
		}
		VoxelShape legacy = outline(state, level, pos);
		return legacy != null ? legacy : shape;
	}

	/**
	 * The outline drawn around the block a player aims at. It is the shape the player aims at, except for stairs, which
	 * 1.8.9 aimed at as they look but drew the whole block around ({@code StairsBlock.method_9529}).
	 */
	public static VoxelShape drawn(final BlockState state, final BlockGetter level, final BlockPos pos, final VoxelShape shape,
			final Function<Feature, GameVersion> versions) {
		if (state.getBlock() instanceof StairBlock) {
			return versions.apply(Features.STAIR_OUTLINE) != GameVersion.CURRENT ? Shapes.block() : shape;
		}
		return aimed(state, level, pos, shape, versions);
	}

	/** The feature that {@code block}'s outline belongs to, or {@code null} for a block that aiming at did not change. */
	private static @Nullable Feature feature(final Block block) {
		return switch (block) {
			case CropBlock _, NetherWartBlock _, StemBlock _, AttachedStemBlock _ -> Features.CROP_OUTLINE;
			case FenceBlock _, WallBlock _ -> Features.FENCE_OUTLINE;
			case RedstoneWireBlock _ -> Features.WIRE_OUTLINE;
			// Mangrove propagules are saplings to the game, but hang from leaves.
			case MangrovePropaguleBlock _ -> null;
			case SaplingBlock _, FlowerBlock _, MushroomBlock _, TallGrassBlock _, BaseTorchBlock _, LeverBlock _,
					TripWireHookBlock _, TripWireBlock _, BaseRailBlock _, VineBlock _ -> Features.SMALL_OUTLINE;
			default -> block == Blocks.DEAD_BUSH ? Features.SMALL_OUTLINE : null;
		};
	}

	/** 1.8.9's outline of a block that has a {@link #feature}, or {@code null} if it is the current one. */
	private static @Nullable VoxelShape outline(final BlockState state, final BlockGetter level, final BlockPos pos) {
		return switch (state.getBlock()) {
			case CropBlock _, NetherWartBlock _ -> CROP;
			// Stems were 4/16 wide, now 2/16, and grew with their age as they still do; one with a fruit was fully grown.
			case StemBlock _ -> Block.column(4.0, 0.0, 2.0 + state.getValue(StemBlock.AGE) * 2.0);
			case AttachedStemBlock _ -> Block.column(4.0, 0.0, 16.0);
			case FenceBlock _ -> box(state.getValue(CrossCollisionBlock.NORTH), state.getValue(CrossCollisionBlock.SOUTH),
					state.getValue(CrossCollisionBlock.WEST), state.getValue(CrossCollisionBlock.EAST), 6.0, 16.0);
			case WallBlock _ -> wall(state.getValue(WallBlock.NORTH) != WallSide.NONE,
					state.getValue(WallBlock.SOUTH) != WallSide.NONE, state.getValue(WallBlock.WEST) != WallSide.NONE,
					state.getValue(WallBlock.EAST) != WallSide.NONE);
			case RedstoneWireBlock _ -> WIRE;
			case FlowerBlock _ -> FLOWER;
			case MushroomBlock _ -> MUSHROOM;
			case WallTorchBlock _ -> TORCH_ON_WALL.get(state.getValue(WallTorchBlock.FACING));
			case RedstoneWallTorchBlock _ -> TORCH_ON_WALL.get(state.getValue(RedstoneWallTorchBlock.FACING));
			case BaseTorchBlock _ -> TORCH;
			case LeverBlock _ -> switch (state.getValue(LeverBlock.FACE)) {
				case FLOOR -> LEVER_ON_FLOOR;
				case WALL -> ON_WALL.get(state.getValue(LeverBlock.FACING));
				case CEILING -> LEVER_ON_CEILING;
			};
			case TripWireHookBlock _ -> ON_WALL.get(state.getValue(TripWireHookBlock.FACING));
			case TripWireBlock _ -> tripwire(state, level, pos);
			case BaseRailBlock rail -> state.getValue(rail.getShapeProperty()).isSlope() ? RAIL_SLOPE : null;
			case VineBlock _ -> vine(state);
			default -> SMALL_PLANT;
		};
	}

	/**
	 * One box around a post in the middle, {@code from} sixteenths from each side of the block, that reaches the sides the
	 * block connects to ({@code FenceBlock.method_9529}).
	 */
	private static VoxelShape box(final boolean north, final boolean south, final boolean west, final boolean east,
			final double from, final double height) {
		return Block.box(west ? 0.0 : from, 0.0, north ? 0.0 : from, east ? 16.0 : 16.0 - from, height, south ? 16.0 : 16.0 - from);
	}

	/** A wall was thinner and 13/16 high where it only ran straight on ({@code WallBlock.method_9529}). */
	private static VoxelShape wall(final boolean north, final boolean south, final boolean west, final boolean east) {
		boolean straight = north && south && !west && !east || west && east && !north && !south;
		return straight ? box(north, south, west, east, 5.0, 13.0) : box(north, south, west, east, 4.0, 16.0);
	}

	/**
	 * 1.8.9 kept in the state whether the tripwire had no solid top below it ({@code TripwireBlock.method_9529}), and
	 * broke it when that changed.
	 */
	private static VoxelShape tripwire(final BlockState state, final BlockGetter level, final BlockPos pos) {
		BlockPos below = pos.below();
		if (level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
			return TRIPWIRE_ON_GROUND;
		}
		return state.getValue(TripWireBlock.ATTACHED) ? TRIPWIRE_ATTACHED : TRIPWIRE_IN_AIR;
	}

	/**
	 * Vines on one side were as thin as now, but on several sides they had one box around all of them, the whole block.
	 * Vines on a side had nothing at the top ({@code VineBlock.method_9529}).
	 */
	private static @Nullable VoxelShape vine(final BlockState state) {
		Direction only = null;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			if (state.getValue(VineBlock.getPropertyForFace(side))) {
				if (only != null) {
					return Shapes.block();
				}
				only = side;
			}
		}
		return only != null ? VINE.get(only) : null;
	}
}
