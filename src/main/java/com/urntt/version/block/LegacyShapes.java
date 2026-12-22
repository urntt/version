package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Minecraft 1.8.9's collision boxes and outlines for the blocks whose shapes changed since, and on which side a shape
 * is asked for. See {@code docs/behavior.md}. Sizes are in sixteenths of a block, as the current game writes them.
 *
 * <p>The shapes are server rules: the server applies its own version, and the client's, for its own collisions and
 * outlines, follows the server's suggestion. A shape asked for in a level or one of its chunks follows the level's
 * side; anything else (path finding regions, the block state cache built at start-up) follows the server's version,
 * which is the current release's unless a server applies another.
 */
public final class LegacyShapes {
	/** A ladder 2/16 thick against the wall it faces away from. */
	public static final Map<Direction, VoxelShape> LADDER = Shapes.rotateHorizontal(Block.boxZ(16.0, 14.0, 16.0));
	/** A lily pad the whole block wide and 0.25/16 high. */
	public static final VoxelShape LILY_PAD = Block.column(16.0, 0.0, 0.25);
	/** The end portal frame without its eye, which was also its outline, and the eye, 6/16 wide. */
	public static final VoxelShape END_PORTAL_FRAME = Block.column(16.0, 0.0, 13.0);
	public static final VoxelShape END_PORTAL_FRAME_WITH_EYE = Shapes.or(END_PORTAL_FRAME, Block.column(6.0, 13.0, 16.0));

	/** A brewing stand's base, the whole block wide and 2/16 high, which was its outline, and its rod, 2/16 wide. */
	public static final VoxelShape BREWING_STAND_BASE = Block.column(16.0, 0.0, 2.0);
	public static final VoxelShape BREWING_STAND = Shapes.or(BREWING_STAND_BASE, Block.column(2.0, 0.0, 14.0));
	/** A cauldron's floor, 5/16 high, and a hopper's base, 10/16 high, inside walls 2/16 thick up to the top. */
	public static final VoxelShape CAULDRON = withWalls(5.0);
	public static final VoxelShape HOPPER = withWalls(10.0);
	/** An anvil, one box 12/16 wide across the axis it faces along. */
	public static final Map<Direction.Axis, VoxelShape> ANVIL = Map.of(
			Direction.Axis.X, Block.box(0.0, 0.0, 2.0, 16.0, 16.0, 14.0),
			Direction.Axis.Z, Block.box(2.0, 0.0, 0.0, 14.0, 16.0, 16.0));

	/** What a cake collided as in 1.7.10, by the bites taken: one sixteenth lower than it looks. */
	public static final List<VoxelShape> CAKE = IntStream.rangeClosed(0, CakeBlock.MAX_BITES)
			.mapToObj(bites -> Block.box(1.0 + bites * 2.0, 0.0, 1.0, 15.0, 7.0, 15.0)).toList();

	/** The panes' and bars' thickness, from 7/16 to 9/16, and their half arms. */
	private static final VoxelShape PANE_WEST = Block.box(0.0, 0.0, 7.0, 8.0, 16.0, 9.0);
	private static final VoxelShape PANE_EAST = Block.box(8.0, 0.0, 7.0, 16.0, 16.0, 9.0);
	private static final VoxelShape PANE_WEST_EAST = Block.box(0.0, 0.0, 7.0, 16.0, 16.0, 9.0);
	private static final VoxelShape PANE_NORTH = Block.box(7.0, 0.0, 0.0, 9.0, 16.0, 8.0);
	private static final VoxelShape PANE_SOUTH = Block.box(7.0, 0.0, 8.0, 9.0, 16.0, 16.0);
	private static final VoxelShape PANE_NORTH_SOUTH = Block.box(7.0, 0.0, 0.0, 9.0, 16.0, 16.0);
	private static final double PANE_FROM = 7.0;
	private static final double PANE_TO = 9.0;

	private LegacyShapes() {
	}

	/** A box the whole block wide up to {@code floor} sixteenths, with walls 2/16 thick up to the top on every side. */
	private static VoxelShape withWalls(final double floor) {
		return Shapes.or(Block.column(16.0, 0.0, floor), Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0),
				Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0), Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0),
				Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0));
	}

	/**
	 * Whether {@code feature} follows an older version for a shape asked for in {@code level}: the client's version in the
	 * client's level, and the server's anywhere else. The collision context is not used: vanilla drops it for blocks without a
	 * collision of their own ({@code BlockBehaviour.getCollisionShape} asks for the shape without it), and an entity
	 * that collides lives on the side of the level it collides in.
	 */
	public static boolean applies(final Feature feature, final BlockGetter level, final CollisionContext context) {
		Level world = level instanceof Level direct ? direct : level instanceof LevelChunk chunk ? chunk.getLevel() : null;
		return !VersionRules.is(feature, GameVersion.CURRENT, world != null && world.isClientSide());
	}

	/**
	 * A pane's or bars' collision in 1.8.9 ({@code HorizontalConnectingBlock.method_0_649}), from the directions it
	 * connects to: along each axis, the half towards the one side it connects to on that axis, or the whole width if it
	 * connects to both sides or to nothing at all. So a pane that connects to nothing is a cross.
	 */
	public static VoxelShape paneCollision(final boolean north, final boolean south, final boolean west, final boolean east) {
		boolean any = north || south || west || east;
		VoxelShape shape = Shapes.empty();
		if ((!west || !east) && any) {
			shape = west ? PANE_WEST : east ? PANE_EAST : shape;
		} else {
			shape = PANE_WEST_EAST;
		}
		if ((!north || !south) && any) {
			shape = north ? Shapes.or(shape, PANE_NORTH) : south ? Shapes.or(shape, PANE_SOUTH) : shape;
		} else {
			shape = Shapes.or(shape, PANE_NORTH_SOUTH);
		}
		return shape;
	}

	/**
	 * A pane's or bars' outline in 1.8.9 ({@code HorizontalConnectingBlock.method_9529}): one box that spans the same
	 * halves or whole widths as the collision, so a pane that connects to nothing has the whole block as its outline.
	 */
	public static VoxelShape paneOutline(final boolean north, final boolean south, final boolean west, final boolean east) {
		boolean any = north || south || west || east;
		double minX = PANE_FROM;
		double maxX = PANE_TO;
		double minZ = PANE_FROM;
		double maxZ = PANE_TO;
		if ((!west || !east) && any) {
			if (west) {
				minX = 0.0;
			} else if (east) {
				maxX = 16.0;
			}
		} else {
			minX = 0.0;
			maxX = 16.0;
		}
		if ((!north || !south) && any) {
			if (north) {
				minZ = 0.0;
			} else if (south) {
				maxZ = 16.0;
			}
		} else {
			minZ = 0.0;
			maxZ = 16.0;
		}
		return Block.box(minX, 0.0, minZ, maxX, 16.0, maxZ);
	}
}
