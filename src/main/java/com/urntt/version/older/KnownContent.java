package com.urntt.version.older;

import com.urntt.version.network.KnownContentPayload;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

/** What one client of an older release has of this one's content. It says so itself, so that no list of it is kept here. */
record KnownContent(Set<EntityType<?>> entities, Set<Identifier> sounds, Set<MobEffect> effects, Set<Block> blocks) {
	static KnownContent of(final KnownContentPayload told) {
		return new KnownContent(find(BuiltInRegistries.ENTITY_TYPE, told.entities()), Set.copyOf(identifiers(told.sounds())),
				find(BuiltInRegistries.MOB_EFFECT, told.effects()), find(BuiltInRegistries.BLOCK, told.blocks()));
	}

	/** Names that this release does not have are left out. */
	private static <T> Set<T> find(final Registry<T> registry, final List<String> names) {
		return identifiers(names).stream().flatMap(name -> registry.getOptional(name).stream()).collect(Collectors.toUnmodifiableSet());
	}

	private static Set<Identifier> identifiers(final List<String> names) {
		return names.stream().map(Identifier::tryParse).filter(name -> name != null).collect(Collectors.toSet());
	}

	boolean has(final SoundEvent sound) {
		return this.sounds.contains(sound.location());
	}

	boolean has(final BlockState state) {
		return this.blocks.contains(state.getBlock());
	}

	/** The sections of {@code chunk} with blocks that the client has. */
	List<ContentMessage> describe(final LevelChunk chunk) {
		List<ContentMessage> sections = new ArrayList<>();
		for (int index = 0; index < chunk.getSectionsCount(); index++) {
			LevelChunkSection section = chunk.getSection(index);
			// Asks the few kinds of blocks in it first, which almost always is enough.
			if (section.hasOnlyAir() || !section.maybeHas(this::has)) {
				continue;
			}
			ContentMessage.Section described = this.describe(section, chunk.getPos().x(), chunk.getSectionYFromSectionIndex(index), chunk.getPos().z());
			if (!described.palette().isEmpty()) {
				sections.add(described);
			}
		}
		return sections;
	}

	private ContentMessage.Section describe(final LevelChunkSection section, final int x, final int y, final int z) {
		List<BlockState> palette = new ArrayList<>();
		int[] runs = new int[2 * ContentMessage.SECTION_BLOCKS];
		int length = 0;
		for (int block = 0; block < ContentMessage.SECTION_BLOCKS; block++) {
			BlockState state = section.getBlockState(block & 15, block >> 8, block >> 4 & 15);
			int number = 0;
			if (this.has(state)) {
				number = palette.indexOf(state) + 1;
				if (number == 0) {
					palette.add(state);
					number = palette.size();
				}
			}
			if (length == 0 || runs[length - 2] != number) {
				runs[length] = number;
				length += 2;
			}
			runs[length - 1]++;
		}
		return new ContentMessage.Section(x, y, z, palette.stream().map(BlockStateParser::serialize).toList(), Arrays.copyOf(runs, length));
	}
}
