package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.urntt.version.feature.Features;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.RedstoneWireBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where players can place blocks, what holds them, and what water does to them. The clicks are a player's. Each side follows the
 * rules by itself, so what the client shows at once has to be what the server says later.
 */
public final class VersionOlderPlacingGameTest implements FabricClientGameTest {
	private static final int SETTLE_TICKS = 3;
	private static final int FLOWING_TICKS = 40;
	private static final String NOTHING = "nothing";

	private ClientGameTestContext context;
	private TestServerContext server;
	/** Where the player stands, looking to the south, and in front of them the place that everything happens at. */
	private BlockPos feet;
	private BlockPos spot;

	@Override
	public void runTest(final ClientGameTestContext testContext) {
		this.context = testContext;
		TestSupport.resetConfig(testContext);
		try (TestSingleplayerContext singleplayer = testContext.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			this.server = singleplayer.getServer();
			this.server.runCommand("gamerule spawn_mobs false");
			this.server.runCommand("gamerule random_tick_speed 0");
			this.server.runCommand("gamemode creative @a");
			this.feet = TestSupport.feet(testContext);
			this.spot = this.feet.south(3);
			this.look(0);
			this.checkTrapdoors();
			this.checkFreePlacing();
			this.checkHolding();
			this.checkAttaching();
			this.checkWire();
			this.checkChests();
			this.checkPlacingInWater();
			this.checkBuckets();
			this.checkFlowingWater();
		}
		TestSupport.resetConfig(testContext);
	}

	private void look(final int yaw) {
		TestSupport.teleport(this.context, this.server, Vec3.atBottomCenterOf(this.feet), yaw);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private void lookAt(final Vec3 target) {
		this.server.runCommand(String.format(Locale.ROOT, "execute anchored eyes run tp @p %.2f %d %.2f facing %.3f %.3f %.3f", this.feet.getX() + 0.5, this.feet.getY(),
				this.feet.getZ() + 0.5, target.x, target.y, target.z));
		waitForServer(this.context, this.server, SETTLE_TICKS);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private void set(final BlockPos pos, final String block) {
		this.server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:%s", pos.getX(), pos.getY(), pos.getZ(), block));
	}

	private void clear() {
		fill(this.server, this.spot.offset(-4, 0, -1), this.spot.offset(4, 5, 5), "minecraft:air");
		this.server.runOnServer(minecraft -> minecraft.overworld().getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> true).forEach(ItemEntity::discard));
		waitForServer(this.context, this.server, SETTLE_TICKS);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private <T> T onServer(final Function<ServerLevel, T> what) {
		return this.server.computeOnServer(minecraft -> what.apply(minecraft.overworld()));
	}

	private static String name(final BlockState state) {
		return state.isAir() ? NOTHING : BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	/** Clicks a block with {@code item} and returns what is at {@code pos} then, on which both sides have to agree at once and later. */
	private String place(final String item, final BlockPos clicked, final Direction side, final double height, final BlockPos pos,
			final Function<BlockState, String> description) {
		CombatScenarios.holdItem(this.context, this.server, "minecraft:" + item);
		this.context.waitFor(client -> BuiltInRegistries.ITEM.getKey(client.player.getMainHandItem().getItem()).getPath().equals(item));
		Vec3 center = Vec3.atCenterOf(clicked);
		Vec3 point = new Vec3(center.x + side.getStepX() * 0.5, side.getAxis().isVertical() ? center.y + side.getStepY() * 0.5 : clicked.getY() + height,
				center.z + side.getStepZ() * 0.5);
		String predicted = this.context.computeOnClient(client -> {
			client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND, new BlockHitResult(point, side, clicked, false));
			return description.apply(client.level.getBlockState(pos));
		});
		waitForServer(this.context, this.server, SETTLE_TICKS);
		this.context.waitTicks(SETTLE_TICKS);
		String onServer = this.onServer(level -> description.apply(level.getBlockState(pos)));
		String onClient = this.context.computeOnClient(client -> description.apply(client.level.getBlockState(pos)));
		check(predicted.equals(onServer) && onClient.equals(onServer), "both sides should agree about " + item + " at the " + side + " side of "
				+ this.onServer(level -> name(level.getBlockState(clicked))) + ", but the client shows " + predicted + " at first and " + onClient
				+ " later, and the server has " + onServer);
		return onServer;
	}

	private String placeOnGround(final String item, final BlockPos pos, final Function<BlockState, String> description) {
		return this.place(item, pos.below(), Direction.UP, 1.0, pos, description);
	}

	/** Takes the block at {@code support} away and returns what is left at {@code pos}, and how many items lie around. */
	private String without(final BlockPos support, final BlockPos pos) {
		this.set(support, "air");
		waitForServer(this.context, this.server, SETTLE_TICKS);
		return this.onServer(level -> name(level.getBlockState(pos)) + " and "
				+ level.getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> true).size() + " items");
	}

	private static String trapdoor(final BlockState state) {
		return !(state.getBlock() instanceof TrapDoorBlock) ? name(state) : state.getValue(TrapDoorBlock.FACING) + " "
				+ state.getValue(TrapDoorBlock.HALF).getSerializedName() + (state.getValue(TrapDoorBlock.OPEN) ? " open" : " closed");
	}

	private void checkTrapdoors() {
		BlockPos wall = this.spot.above();
		BlockPos pos = wall.north();
		compare(this.context, Features.FREE_TRAPDOOR, "trapdoors at the side of stone, glass, glowstone, a slab, and stairs", () -> {
			List<String> placed = new ArrayList<>();
			for (String support : new String[] {"stone", "glass", "glowstone", "oak_slab", "oak_stairs"}) {
				this.clear();
				this.set(wall, support);
				placed.add(this.place("oak_trapdoor", wall, Direction.NORTH, 0.3, pos, VersionOlderPlacingGameTest::trapdoor));
			}
			return String.join(", ", placed);
		}, "north bottom closed, nothing, north bottom closed, north bottom closed, north bottom closed",
				"north bottom closed, north bottom closed, north bottom closed, north bottom closed, north bottom closed");
		compare(this.context, Features.FREE_TRAPDOOR, "trapdoors on the ground, below a ceiling, and below a block of redstone", () -> {
			this.clear();
			String placed = this.placeOnGround("oak_trapdoor", this.spot, VersionOlderPlacingGameTest::trapdoor);
			this.clear();
			this.set(wall.above(), "stone");
			placed += ", " + this.place("oak_trapdoor", wall.above(), Direction.DOWN, 0.0, wall, VersionOlderPlacingGameTest::trapdoor);
			this.clear();
			this.set(wall, "stone");
			this.set(pos.above(), "redstone_block");
			return placed + ", " + this.place("oak_trapdoor", wall, Direction.NORTH, 0.7, pos, VersionOlderPlacingGameTest::trapdoor);
		}, "nothing, nothing, north top closed", "north bottom closed, north top closed, north top open");
		compare(this.context, Features.FREE_TRAPDOOR, "what is left of a trapdoor without the block at its hinges", () -> {
			this.clear();
			this.set(wall, "stone");
			this.place("oak_trapdoor", wall, Direction.NORTH, 0.3, pos, VersionOlderPlacingGameTest::trapdoor);
			return this.without(wall, pos);
		}, "nothing and 1 items", "oak_trapdoor and 0 items");
		this.clear();
	}

	private void checkFreePlacing() {
		BlockPos wall = this.spot.above(2);
		BlockPos pos = wall.north();
		String[] items = {"oak_fence_gate", "carved_pumpkin", "jack_o_lantern", "pumpkin", "flower_pot", "red_bed"};
		compare(this.context, Features.FREE_PLACING, "what can be placed above nothing at the side of a block", () -> Stream.of(items).filter(item -> {
			this.clear();
			this.set(wall, "stone");
			return !this.place(item, wall, Direction.NORTH, 0.5, pos, VersionOlderPlacingGameTest::name).equals(NOTHING);
		}).collect(Collectors.joining(" ")), "", "oak_fence_gate carved_pumpkin jack_o_lantern pumpkin flower_pot");
		for (String below : new String[] {"stone", "glass", "oak_slab"}) {
			boolean holdsAll = below.equals("stone");
			compare(this.context, Features.FREE_PLACING, "what can be placed on top of " + below, () -> Stream.of(items).filter(item -> {
				this.clear();
				fill(this.server, this.spot, this.spot.south(), "minecraft:" + below);
				return !this.place(item, this.spot, Direction.UP, 1.0, this.spot.above(), VersionOlderPlacingGameTest::name).equals(NOTHING);
			}).collect(Collectors.joining(" ")), holdsAll ? String.join(" ", items) : "oak_fence_gate", String.join(" ", items));
		}
		compare(this.context, Features.FREE_PLACING, "a bed whose head is above nothing, and a bed and a door on the ground at the side of a block", () -> {
			this.clear();
			this.set(this.spot, "stone");
			String placed = this.place("red_bed", this.spot, Direction.UP, 1.0, this.spot.above(), VersionOlderPlacingGameTest::name);
			for (String item : new String[] {"red_bed", "oak_door"}) {
				this.clear();
				BlockPos block = this.spot.east();
				this.set(block, "stone");
				placed += ", " + this.place(item, block, Direction.WEST, 0.5, this.spot, VersionOlderPlacingGameTest::name);
			}
			return placed;
		}, "nothing, nothing, nothing", "red_bed, red_bed, oak_door");
		compare(this.context, Features.FREE_PLACING, "a door on the ground", () -> {
			this.clear();
			return this.placeOnGround("oak_door", this.spot, VersionOlderPlacingGameTest::name);
		}, "oak_door", "oak_door");
		compare(this.context, Features.FREE_PLACING, "what is left of a flower pot without the block below", () -> {
			this.clear();
			this.set(this.spot, "stone");
			this.place("flower_pot", this.spot, Direction.UP, 1.0, this.spot.above(), VersionOlderPlacingGameTest::name);
			return this.without(this.spot, this.spot.above());
		}, "nothing and 1 items", "flower_pot and 0 items");
		this.clear();
	}

	private static BlockState parse(final String block) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, "minecraft:" + block, false).blockState();
		} catch (CommandSyntaxException e) {
			throw new IllegalArgumentException(block, e);
		}
	}

	/** What each of many blocks holds on top, at its side, and below it, one letter for each thing. */
	private void checkHolding() {
		Map<String, String> onTop = new LinkedHashMap<>();
		onTop.put("T", "torch");
		onTop.put("R", "rail");
		onTop.put("P", "repeater");
		onTop.put("C", "comparator");
		onTop.put("W", "redstone_wire");
		onTop.put("L", "stone_pressure_plate");
		onTop.put("D", "oak_door[half=lower]");
		onTop.put("B", "stone_button[face=floor]");
		Map<String, String> atSide = new LinkedHashMap<>();
		atSide.put("t", "wall_torch[facing=north]");
		atSide.put("r", "redstone_wall_torch[facing=north]");
		atSide.put("h", "ladder[facing=north]");
		atSide.put("k", "tripwire_hook[facing=north]");
		atSide.put("b", "stone_button[face=wall,facing=north]");
		Map<String, String> below = Map.of("v", "lever[face=ceiling]");
		String all = "TRPCWLDB trhkb v";
		String top = "TRPCWLDB  ";
		// What holds them, and what it holds in 1.8.9 and now.
		String[][] supports = {{"stone", all, all}, {"soul_sand", all, all}, {"oak_slab[type=double]", all, all}, {"slime_block", all, all},
				{"packed_ice", all, all}, {"spawner", all, all}, {"redstone_block", "TRPCWLDB tr ", all}, {"glass", "T  ", all}, {"white_stained_glass", "T  ", all},
				{"ice", "  ", all}, {"sea_lantern", "  ", all}, {"glowstone", "W  ", all}, {"tnt", "  ", all}, {"beacon", "  ", all}, {"oak_leaves", "  ", "  "},
				{"piston[facing=up]", "  ", all}, {"oak_slab[type=top]", top, top}, {"oak_slab", "  ", "  v"}, {"oak_stairs[half=top,facing=north]", top, "TRPCWLDB trhkb "},
				{"oak_stairs[facing=north]", "  ", " trhkb v"}, {"hopper", top, "RPCWL  "}, {"oak_fence", "TL  ", "TL  "}, {"cobblestone_wall", "T  ", "TL  "},
				{"snow[layers=7]", top, "  v"}, {"snow[layers=8]", "  ", all}, {"farmland", "  ", "  v"}, {"anvil", "  ", "TL  "}};
		compare(this.context, Features.ATTACHING, "what blocks hold", () -> this.onServer(level -> Stream.of(supports).map(support -> {
			level.setBlock(this.spot, parse(support[0]), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			String held = held(level, onTop, this.spot.above()) + " " + held(level, atSide, this.spot.north()) + " " + held(level, below, this.spot.below());
			level.setBlock(this.spot, parse("air"), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			return support[0] + ": " + held;
		}).collect(Collectors.joining("; "))), table(supports, 1), table(supports, 2));
	}

	private static String table(final String[][] supports, final int column) {
		return Stream.of(supports).map(support -> support[0] + ": " + support[column]).collect(Collectors.joining("; "));
	}

	private static String held(final ServerLevel level, final Map<String, String> blocks, final BlockPos pos) {
		return blocks.entrySet().stream().filter(block -> parse(block.getValue()).canSurvive(level, pos)).map(Map.Entry::getKey).collect(Collectors.joining());
	}

	private void checkAttaching() {
		String[] items = {"torch", "redstone_torch", "ladder", "stone_button", "lever", "tripwire_hook"};
		for (String support : new String[] {"stone", "glass"}) {
			compare(this.context, Features.ATTACHING, "what goes to the side of " + support + " above the ground", () -> Stream.of(items).map(item -> {
				this.clear();
				this.set(this.spot, support);
				return this.place(item, this.spot, Direction.NORTH, 0.5, this.spot.north(), state -> name(state)
						+ (state.toString().contains("face=floor") ? " on the ground" : ""));
			}).collect(Collectors.joining(", ")), support.equals("stone") ? "wall_torch, redstone_wall_torch, ladder, stone_button, lever, tripwire_hook"
					: "torch, redstone_torch, nothing, nothing, nothing, nothing", "wall_torch, redstone_wall_torch, ladder, stone_button, lever, tripwire_hook");
		}
		String[][] blocks = {{"torch", "up"}, {"wall_torch[facing=north]", "north"}, {"ladder[facing=north]", "north"}, {"rail", "up"}, {"powered_rail", "up"},
				{"repeater", "up"}, {"stone_pressure_plate", "up"}, {"redstone_wire", "up"}, {"lever[face=wall,facing=north]", "north"}, {"tripwire_hook[facing=north]", "north"}};
		compare(this.context, Features.ATTACHING, "what stays when stone becomes glowstone", () -> Stream.of(blocks).filter(block -> {
			this.clear();
			this.set(this.spot, "stone");
			BlockPos pos = this.spot.relative(Direction.byName(block[1]));
			this.set(pos, block[0]);
			this.set(this.spot, "glowstone");
			waitForServer(this.context, this.server, SETTLE_TICKS);
			return !this.onServer(level -> level.getBlockState(pos).isAir());
		}).map(block -> block[0].replaceAll("\\[.*", "")).collect(Collectors.joining(" ")), "redstone_wire",
				"torch wall_torch ladder rail powered_rail repeater stone_pressure_plate redstone_wire lever tripwire_hook");
		compare(this.context, Features.ATTACHING, "what is left of a rail that goes up at the side of glass", () -> {
			this.clear();
			this.set(this.spot.south(), "glass");
			this.set(this.spot, "rail[shape=ascending_south]");
			this.set(this.spot.north(), "stone");
			waitForServer(this.context, this.server, SETTLE_TICKS);
			return this.onServer(level -> name(level.getBlockState(this.spot)));
		}, NOTHING, "rail");
		this.clear();
	}

	private void checkWire() {
		compare(this.context, Features.ATTACHING, "how wire goes up to other wire on stone, a slab, and glowstone", () -> Stream.of("stone", "oak_slab[type=top]", "glowstone").map(block -> {
			this.clear();
			this.set(this.spot.south(), block);
			this.set(this.spot.south().above(), "redstone_wire");
			this.set(this.spot, "redstone_wire");
			waitForServer(this.context, this.server, SETTLE_TICKS);
			return this.onServer(level -> level.getBlockState(this.spot).getValue(RedstoneWireBlock.SOUTH).getSerializedName());
		}).collect(Collectors.joining(" ")), "up none none", "up side up");
		this.clear();
	}

	private static String chest(final BlockState state) {
		return !(state.getBlock() instanceof ChestBlock) ? name(state) : state.getValue(ChestBlock.FACING) + " " + state.getValue(ChestBlock.TYPE).getSerializedName();
	}

	/** Places a chest while looking to {@code yaw}, and returns what is there then. */
	private String placeChest(final String chest, final BlockPos pos, final int yaw) {
		this.look(yaw);
		return this.placeOnGround(chest, pos, VersionOlderPlacingGameTest::chest);
	}

	private String chests(final BlockPos... places) {
		return this.onServer(level -> Stream.of(places).map(pos -> chest(level.getBlockState(pos))).collect(Collectors.joining(", ")));
	}

	private void checkChests() {
		BlockPos west = this.spot;
		BlockPos east = this.spot.east();
		for (int yaw : new int[] {0, 180, 90}) {
			compare(this.context, Features.CHEST_PAIRS, "two chests, placed looking to 0 and " + yaw + " degrees", () -> {
				this.clear();
				this.placeChest("chest", west, 0);
				this.placeChest("chest", east, yaw);
				return this.chests(west, east);
			}, yaw == 180 ? "south right, south left" : "north left, north right",
					yaw == 0 ? "north left, north right" : yaw == 180 ? "north single, south single" : "north single, east single");
		}
		compare(this.context, Features.CHEST_PAIRS, "two chests, placed looking along them, without and with a block in front of them, and behind each other", () -> {
			this.clear();
			this.placeChest("chest", west, 90);
			this.placeChest("chest", east, 90);
			String placed = this.chests(west, east);
			this.clear();
			this.set(west.south(), "stone");
			this.placeChest("chest", west, 90);
			this.placeChest("chest", east, 90);
			placed += "; " + this.chests(west, east);
			this.clear();
			this.placeChest("chest", west, 0);
			this.placeChest("chest", west.south(), 0);
			return placed + "; " + this.chests(west, west.south());
		}, "south right, south left; north left, north right; east left, east right", "east single, east single; east single, east single; north single, north single");
		compare(this.context, Features.CHEST_PAIRS, "a chest next to two that are together, and one between two others", () -> {
			this.clear();
			this.placeChest("chest", west, 0);
			this.placeChest("chest", east, 0);
			String placed = this.placeChest("chest", east.east(), 0);
			this.clear();
			this.placeChest("chest", west, 0);
			this.placeChest("chest", east.east(), 0);
			return placed + "; " + this.placeChest("chest", east, 0);
		}, "nothing; nothing", "north single; north left");
		compare(this.context, Features.CHEST_PAIRS, "a trapped chest next to another chest, and a chest next to one that a sneaking player places", () -> {
			this.clear();
			this.placeChest("chest", west, 0);
			this.placeChest("trapped_chest", east, 0);
			String placed = this.chests(west, east);
			this.clear();
			this.context.getInput().holdKey(options -> options.keyShift);
			this.context.waitTicks(SETTLE_TICKS);
			this.placeChest("chest", west, 0);
			this.placeChest("chest", east, 0);
			this.context.getInput().releaseKey(options -> options.keyShift);
			this.context.waitTicks(SETTLE_TICKS);
			placed += "; " + this.chests(west, east);
			this.set(west, "air");
			waitForServer(this.context, this.server, SETTLE_TICKS);
			return placed + ", and without the first one " + this.chests(east);
		}, "north single, north single; north left, north right, and without the first one north single",
				"north single, north single; north single, north single, and without the first one north single");
		this.look(0);
		this.clear();
	}

	private static String wetness(final BlockState state) {
		return name(state) + (state.getFluidState().isEmpty() ? " dry" : state.getFluidState().isSource() ? " wet" : " flowing");
	}

	/** A source of water at the spot, which has stone on all sides. */
	private void fillPool() {
		this.clear();
		fill(this.server, this.spot.offset(-1, 0, -1), this.spot.offset(1, 0, 1), "minecraft:stone");
		this.set(this.spot, "water");
		waitForServer(this.context, this.server, SETTLE_TICKS);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private void checkPlacingInWater() {
		String[] items = {"oak_slab", "oak_stairs", "oak_fence", "chest", "ladder", "rail", "oak_sign", "oak_leaves", "glass_pane", "sea_pickle", "tube_coral", "stone"};
		compare(this.context, Features.WATERLOGGING, "what has water in it when it is placed in a source", () -> Stream.of(items).filter(item -> {
			this.fillPool();
			BlockPos clicked = item.equals("ladder") ? this.spot.south() : this.spot.below();
			String placed = this.place(item, clicked, item.equals("ladder") ? Direction.NORTH : Direction.UP, 0.5, this.spot, VersionOlderPlacingGameTest::wetness);
			check(placed.startsWith(item + " "), item + " should be placed in the water, but there is " + placed);
			return placed.endsWith(" wet");
		}).collect(Collectors.joining(" ")), "sea_pickle tube_coral", "oak_slab oak_stairs oak_fence chest ladder rail oak_sign oak_leaves glass_pane sea_pickle tube_coral");
		this.clear();
	}

	/** Uses a bucket of water on what the player looks at, and returns what both sides have at the places then. */
	private String pour(final Vec3 target, final BlockPos... places) {
		this.lookAt(target);
		CombatScenarios.holdItem(this.context, this.server, "minecraft:water_bucket");
		this.context.waitFor(client -> client.player.getMainHandItem().is(Items.WATER_BUCKET));
		this.context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
		String predicted = this.context.computeOnClient(client -> Stream.of(places).map(pos -> wetness(client.level.getBlockState(pos))).collect(Collectors.joining(", ")));
		String onServer = "";
		for (int tick = 0; tick < SETTLE_TICKS && !onServer.contains("w"); tick++) {
			waitForServer(this.context, this.server, 1);
			onServer = this.onServer(level -> Stream.of(places).map(pos -> wetness(level.getBlockState(pos))).collect(Collectors.joining(", ")));
		}
		// The client only learns from the server that a block holds water now.
		check(predicted.equals(onServer) || predicted.equals(onServer.replaceAll("(oak_slab|rail) wet", "$1 dry")),
				"both sides should agree about where the water goes, but the client has " + predicted + " and the server " + onServer);
		return onServer;
	}

	private void checkBuckets() {
		compare(this.context, Features.WATERLOGGING, "what a bucket of water does to the top of a slab and the block above, and to a rail in front of the clicked block", () -> {
			this.clear();
			this.set(this.spot, "oak_slab");
			String poured = this.pour(Vec3.atBottomCenterOf(this.spot).add(0.0, 0.5, 0.0), this.spot, this.spot.above());
			this.clear();
			this.set(this.spot, "stone");
			this.set(this.spot.north(), "rail");
			return poured + "; " + this.pour(Vec3.atCenterOf(this.spot).add(0.0, 0.0, -0.5), this.spot.north());
		}, "oak_slab dry, water wet; water wet", "oak_slab wet, nothing dry; rail wet");
		this.look(0);
		this.clear();
	}

	private void checkFlowingWater() {
		compare(this.context, Features.WATERLOGGING, "a rail and a slab next to water, and a slab between two sources", () -> {
			this.clear();
			fill(this.server, this.spot.offset(-3, 0, -1), this.spot.offset(3, 0, 1), "minecraft:stone");
			this.set(this.spot.east(), "rail");
			this.set(this.spot.west(), "oak_slab");
			this.set(this.spot, "water");
			waitForServer(this.context, this.server, FLOWING_TICKS);
			String flowed = this.onServer(level -> wetness(level.getBlockState(this.spot.east())) + ", " + wetness(level.getBlockState(this.spot.west())));
			this.set(this.spot.west(2), "water");
			waitForServer(this.context, this.server, FLOWING_TICKS);
			return flowed + "; " + this.onServer(level -> wetness(level.getBlockState(this.spot.west())));
		}, "water flowing, oak_slab dry; oak_slab dry", "rail dry, oak_slab dry; oak_slab wet");
		compare(this.context, Features.WATERLOGGING, "a slab that had water in it before", () -> {
			this.clear();
			this.set(this.spot, "oak_slab[waterlogged=true]");
			waitForServer(this.context, this.server, FLOWING_TICKS);
			return this.onServer(level -> wetness(level.getBlockState(this.spot)) + ", next to it " + wetness(level.getBlockState(this.spot.east())));
		}, "oak_slab wet, next to it water flowing", "oak_slab wet, next to it water flowing");
		this.clear();
	}
}
