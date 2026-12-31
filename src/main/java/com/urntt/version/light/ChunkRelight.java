package com.urntt.version.light;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * Has the light of one chunk worked out again after {@link WaterLight} has changed. Whatever light changes with it depends on
 * water or ice, so the light engine only has to look at those.
 */
final class ChunkRelight {
	private final Level level;
	private final LevelChunk chunk;
	/** The next section to look at, from the top down. */
	private int section;

	ChunkRelight(final Level level, final LevelChunk chunk) {
		this.level = level;
		this.chunk = chunk;
		this.section = chunk.getSectionsCount() - 1;
	}

	LevelChunk chunk() {
		return this.chunk;
	}

	/** Whether nothing of the chunk is left to look at. */
	boolean isDone() {
		return this.section < 0;
	}

	/** Looks at the next section. Returns how many blocks there are for the light engine. */
	int step() {
		int index = this.section--;
		LevelChunkSection blocks = this.chunk.getSection(index);
		if (blocks.hasOnlyAir() || !blocks.maybeHas(WaterLight::isDim)) {
			return 0;
		}
		int count = 0;
		BlockPos origin = SectionPos.of(this.chunk.getPos(), this.chunk.getSectionYFromSectionIndex(index)).origin();
		for (int y = SectionPos.SECTION_SIZE - 1; y >= 0; y--) {
			for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
				for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
					if (WaterLight.isDim(blocks.getBlockState(x, y, z))) {
						this.level.getLightEngine().checkBlock(origin.offset(x, y, z));
						count++;
					}
				}
			}
		}
		return count;
	}
}
