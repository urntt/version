package com.urntt.version.client.texture;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * How the textures that 26.4.1's own pack with older textures lacks come from those of 1.8.9. Most have only moved.
 * 26.4.1 arranges a few differently, for which the parts of 1.8.9's are put where its models take them from.
 */
final class LegacyPictures {
	private static final int TILE = 16;
	private static final int MOB_TEXTURE = 64;
	private static final int TITLE_TEXTURE_WIDTH = 16;
	private static final int TITLE_TEXTURE_HEIGHT = 128;
	/** Where the legs of a bed start, and their size. */
	private static final int LEGS_Y = 13;
	private static final int LEG = 3;
	/** The part of the crossing of redstone dust that is there without any connection. */
	private static final Area DOT = new Area(5, 5, 6, 6);
	/** The parts of a villager that 1.8.9's model does not have: the hat, and its brim. */
	private static final List<Area> HAT = List.of(new Area(32, 0, 32, 18), new Area(30, 47, 34, 17));
	/** The right and the left arm of a player, and how wide and long they are. */
	private static final List<Area> ARMS = List.of(new Area(40, 16, 16, 16), new Area(32, 48, 16, 16));
	private static final int ARM = 4;
	private static final int ARM_LENGTH = 12;
	private static final String RED_BED = "block/red_bed_";

	private static final Map<String, LegacyPicture> ALL = new TreeMap<>();

	static {
		addBlocks();
		addItems();
		addMobs();
		addScreens();
	}

	private LegacyPictures() {
	}

	/** Every texture by its name in 26.4.1: the path below {@code assets/minecraft/textures}, without the file extension. */
	static Map<String, LegacyPicture> all() {
		return ALL;
	}

	private static void copy(final String legacy, final String name) {
		ALL.put(name, LegacyPicture.copy(legacy));
	}

	private static void addBlocks() {
		for (String wood : List.of("acacia", "birch", "dark_oak", "jungle")) {
			copy("blocks/door_" + wood + "_lower", "block/" + wood + "_door_bottom");
			copy("blocks/door_" + wood + "_upper", "block/" + wood + "_door_top");
		}
		for (String color : List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray", "cyan", "purple", "blue",
				"brown", "green", "red", "black")) {
			copy("blocks/wool_colored_" + color, "block/" + color + "_wool");
		}
		copy("blocks/wool_colored_silver", "block/light_gray_wool");
		copy("blocks/cauldron_side", "block/cauldron_side");
		copy("blocks/double_plant_paeonia_top", "block/peony_top");
		// 1.8.9's look the same from all sides.
		for (String side : List.of("front", "back", "side", "conditional")) {
			copy("blocks/command_block", "block/command_block_" + side);
		}
		// Blue itself, while the newer one gets the color of the biome.
		ALL.put("block/water_still", LegacyPicture.animated("blocks/water_still", "block/water_still"));
		ALL.put("block/water_flow", LegacyPicture.animated("blocks/water_flow", "block/water_flow"));
		// Behind glass and leaves, where 1.8.9's water looks as it does elsewhere.
		ALL.put("block/water_overlay", LegacyPicture.animated("blocks/water_flow", "block/water_flow"));
		ALL.put("block/redstone_dust_line0", LegacyPicture.painted(sources -> turned(sources.getFirst(), Turn.QUARTER), "blocks/redstone_dust_line"));
		ALL.put("block/redstone_dust_line1",
				LegacyPicture.painted(sources -> turned(turned(sources.getFirst(), Turn.QUARTER), Turn.HALF), "blocks/redstone_dust_line"));
		ALL.put("block/redstone_dust_dot", LegacyPicture.painted(sources -> new Picture(TILE, TILE)
				.put(sources.getFirst(), DOT, DOT.x(), DOT.y(), Turn.NONE), "blocks/redstone_dust_cross"));
		addBed("foot_up", "feet_top", Turn.QUARTER_MIRRORED);
		addBed("head_up", "head_top", Turn.QUARTER_MIRRORED);
		addBed("foot_east", "feet_side", Turn.NONE);
		addBed("foot_west", "feet_side", Turn.MIRRORED);
		addBed("head_east", "head_side", Turn.NONE);
		addBed("head_west", "head_side", Turn.MIRRORED);
		addBed("foot_south", "feet_end", Turn.NONE);
		ALL.put("block/bed_head_north", bed("block/bed_head_north", "head_end", Turn.NONE));
	}

	private static void addBed(final String part, final String legacy, final Turn turn) {
		ALL.put(RED_BED + part, bed(RED_BED + part, legacy, turn));
	}

	/** 1.8.9's beds lack the sides of the legs that only 26.4.1's model shows, so those stay. */
	private static LegacyPicture bed(final String name, final String legacy, final Turn turn) {
		return LegacyPicture.over(name, sources -> {
			Picture older = turned(sources.get(0), turn);
			Picture art = sources.get(1).copy();
			return turn == Turn.QUARTER_MIRRORED ? older : art.put(older, older.whole(), 0, 0, Turn.NONE);
		}, "blocks/bed_" + legacy);
	}

	private static void addItems() {
		copy("items/boat", "item/oak_boat");
		copy("items/book_enchanted", "item/enchanted_book");
		copy("items/fish_cod_raw", "item/cod");
		copy("items/fish_cod_cooked", "item/cooked_cod");
		copy("items/fish_salmon_raw", "item/salmon");
		copy("items/fish_salmon_cooked", "item/cooked_salmon");
		copy("items/fish_clownfish_raw", "item/tropical_fish");
		copy("items/fish_pufferfish_raw", "item/pufferfish");
		copy("items/map_empty", "item/map");
		copy("items/map_filled", "item/filled_map");
		copy("items/name_tag", "item/name_tag");
		copy("items/porkchop_cooked", "item/cooked_porkchop");
	}

	private static void addMobs() {
		copy("entity/arrow", "entity/projectiles/arrow");
		copy("entity/chicken", "entity/chicken/chicken_temperate");
		copy("entity/skeleton/skeleton", "entity/skeleton/skeleton");
		copy("entity/skeleton/wither_skeleton", "entity/skeleton/wither_skeleton");
		// Only the newer model has a muzzle, whose part is in the lower half.
		ALL.put("entity/cow/mooshroom_red", LegacyPicture.over("entity/cow/mooshroom_red", sources -> {
			Picture legacy = sources.get(0);
			Picture art = sources.get(1).copy();
			return art.clear(legacy.whole()).put(legacy, legacy.whole(), 0, 0, Turn.NONE);
		}, "entity/cow/mooshroom"));
		// What heads of players without a name show. 1.8.9's Steve has wide arms.
		ALL.put("entity/player/slim/steve", LegacyPicture.over("entity/player/wide/steve", sources -> withThinArms(sources.getFirst())));
		addVillagers();
	}

	/** Leaves out one of the four columns of pixels at the front and the back of each arm, and at its ends. */
	private static Picture withThinArms(final Picture player) {
		Picture picture = player.copy();
		for (Area arm : ARMS) {
			picture.clear(arm);
			int x = arm.x();
			int below = arm.y() + ARM;
			picture.put(player, new Area(x, below, ARM + ARM - 1, ARM_LENGTH), x, below, Turn.NONE);
			picture.put(player, new Area(x + 2 * ARM, below, ARM + ARM - 1, ARM_LENGTH), x + 2 * ARM - 1, below, Turn.NONE);
			picture.put(player, new Area(x + ARM, arm.y(), ARM - 1, ARM), x + ARM, arm.y(), Turn.NONE);
			picture.put(player, new Area(x + 2 * ARM, arm.y(), ARM - 1, ARM), x + 2 * ARM - 1, arm.y(), Turn.NONE);
		}
		return picture;
	}

	/**
	 * 1.8.9's villagers have one texture with everything, which goes over the newer release's first layer. They show neither
	 * where they come from nor how good they are at their trade.
	 */
	private static void addVillagers() {
		String villager = "entity/villager/villager";
		ALL.put(villager, LegacyPicture.over(villager, sources -> bareheaded(sources.getFirst())));
		Map<String, List<String>> professions = Map.of(
				"farmer", List.of("farmer", "fisherman", "shepherd", "fletcher"),
				"librarian", List.of("librarian", "cartographer"),
				"priest", List.of("cleric"),
				"smith", List.of("armorer", "weaponsmith", "toolsmith"),
				"butcher", List.of("butcher", "leatherworker"));
		professions.forEach((legacy, newer) -> newer.forEach(profession -> {
			ALL.put("entity/villager/profession/" + profession,
					LegacyPicture.painted(sources -> bareheaded(sources.getFirst()), "entity/villager/" + legacy));
			addEmpty("entity/zombie_villager/profession/" + profession);
		}));
		for (String mob : List.of("entity/villager/", "entity/zombie_villager/")) {
			List.of("mason", "nitwit").forEach(profession -> addEmpty(mob + "profession/" + profession));
			List.of("desert", "jungle", "plains", "savanna", "snow", "swamp", "taiga").forEach(type -> addEmpty(mob + "type/" + type));
			List.of("stone", "iron", "gold", "emerald", "diamond").forEach(level -> addEmpty(mob + "profession_level/" + level));
		}
	}

	private static void addEmpty(final String name) {
		ALL.put(name, LegacyPicture.painted(sources -> new Picture(MOB_TEXTURE, MOB_TEXTURE)));
	}

	private static Picture bareheaded(final Picture villager) {
		Picture picture = villager.copy();
		HAT.forEach(picture::clear);
		return picture;
	}

	private static void addScreens() {
		for (String armor : List.of("helmet", "chestplate", "leggings", "boots")) {
			copy("items/empty_armor_slot_" + armor, "gui/sprites/container/slot/" + armor);
		}
		copy("gui/book", "gui/book");
		// Drawn in two halves.
		copy("gui/title/minecraft", "gui/title/minecraft");
		String[] faces = TitlePanorama.FACES.toArray(String[]::new);
		for (int face = 0; face < faces.length; face++) {
			int painted = face;
			ALL.put(faces[face], LegacyPicture.painted(sources -> new TitlePanorama(sources).blurred(painted), faces));
		}
		ALL.put("gui/title/background/panorama_overlay",
				LegacyPicture.painted(sources -> TitlePanorama.shade(TITLE_TEXTURE_WIDTH, TITLE_TEXTURE_HEIGHT)));
	}

	private static Picture turned(final Picture picture, final Turn turn) {
		return new Picture(picture.width(), picture.height()).put(picture, picture.whole(), 0, 0, turn);
	}
}
