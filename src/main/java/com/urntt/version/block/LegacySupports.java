package com.urntt.version.block;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.StainedGlassBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** Which blocks hold others in 1.8.9. Unlike in the current release, a few lists decide, not the shape of the block. */
public final class LegacySupports {
	/** 1.8.9 looks for this number, although snow can have one layer more, which then holds nothing. */
	private static final int LAYERS_OF_HOLDING_SNOW = 7;

	private LegacySupports() {
	}

	/** Whether {@code feature} follows 1.8.9 in {@code level}. The generation of the world always follows the current release. */
	public static boolean isOlder(final BlockGetter level, final Feature feature) {
		return level instanceof Level world && VersionRules.is(feature, GameVersion.V1_8_9, world.isClientSide());
	}

	/** An opaque full block that gives no power. 1.8.9 and the current release agree on those. */
	public static boolean holdsSides(final BlockGetter level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.isRedstoneConductor(level, pos) && !(state.getBlock() instanceof SnowLayerBlock);
	}

	/** An opaque full block, which may also give power, such as a block of redstone. */
	public static boolean isOpaqueAndFull(final BlockGetter level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return holdsSides(level, pos) || state.isSignalSource() && state.isCollisionShapeFullBlock(level, pos);
	}

	/** What everything that lies on top of a block needs, except for torches. */
	public static boolean holdsOnTop(final BlockGetter level, final BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return isOpaqueAndFull(level, pos) || switch (state.getBlock()) {
			case StairBlock stairs -> state.getValue(StairBlock.HALF) == Half.TOP;
			case SlabBlock slab -> state.getValue(SlabBlock.TYPE) == SlabType.TOP;
			case SnowLayerBlock snow -> state.getValue(SnowLayerBlock.LAYERS) == LAYERS_OF_HOLDING_SNOW;
			case HopperBlock hopper -> true;
			default -> false;
		};
	}

	/** What a torch needs to stand on. */
	public static boolean holdsTorchOnTop(final BlockGetter level, final BlockPos pos) {
		Block block = level.getBlockState(pos).getBlock();
		return block instanceof FenceBlock || block instanceof WallBlock || block == Blocks.GLASS || block instanceof StainedGlassBlock || holdsOnTop(level, pos);
	}

	/** What a trapdoor needs at its hinges. */
	public static boolean holdsTrapdoor(final BlockGetter level, final BlockPos pos) {
		Block block = level.getBlockState(pos).getBlock();
		return block == Blocks.GLOWSTONE || block instanceof SlabBlock || block instanceof StairBlock || isOpaqueAndFull(level, pos);
	}
}
