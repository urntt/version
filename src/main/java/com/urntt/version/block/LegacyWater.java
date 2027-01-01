package com.urntt.version.block;

import com.urntt.version.feature.Features;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseCoralPlantTypeBlock;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ConduitBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;

/** {@link Features#WATERLOGGING}: in 1.8.9, a block was water or something else. */
public final class LegacyWater {
	private LegacyWater() {
	}

	/** Whether {@code block} can have water in it now, but not by 1.8.9's rule. Those that are of no use without it always can. */
	public static boolean isDry(final BlockGetter level, final Block block) {
		return block instanceof SimpleWaterloggedBlock
				&& !(block instanceof BaseCoralPlantTypeBlock || block instanceof SeaPickleBlock || block instanceof ConduitBlock)
				&& LegacySupports.isOlder(level, Features.WATERLOGGING);
	}

	/** Whether {@code block} is washed away by 1.8.9's rule, although it can have water in it now. Water flows around the others. */
	public static boolean isWashedAway(final BlockGetter level, final Block block) {
		return block instanceof BaseRailBlock && isDry(level, block);
	}
}
