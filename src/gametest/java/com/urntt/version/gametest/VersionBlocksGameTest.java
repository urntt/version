package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.checkClose;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Measures the block and sound features in a singleplayer world, each in both of its versions: the collision on the
 * client and on the integrated server, which follows the host, and the outline the client draws and aims at, and, where
 * it shows in play, how the player moves against the block; the breaking speed on both sides; the half a slab goes to
 * when the client uses it on a block's side; and the sounds the client plays for a hit and for putting on armor.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionBlocksGameTest implements FabricClientGameTest {
	/** 1.8.9's collision of blocks made of several boxes, also checked on a real 1.8.9 server. */
	static final VoxelShape LONE_PANE_1_8_9 = Shapes.or(Block.box(0.0, 0.0, 7.0, 16.0, 16.0, 9.0),
			Block.box(7.0, 0.0, 0.0, 9.0, 16.0, 16.0));
	static final VoxelShape BREWING_STAND_1_8_9 = Shapes.or(Block.column(16.0, 0.0, 2.0), Block.column(2.0, 0.0, 14.0));
	static final VoxelShape CAULDRON_1_8_9 = walledBox(5.0);
	static final VoxelShape HOPPER_1_8_9 = walledBox(10.0);
	/** 1.8.9's factors of the breaking speed for Mining Fatigue I to VI. */
	private static final float[] FATIGUE_1_8_9 = {0.3F, 0.09F, 0.0027F, 8.1E-4F, 8.1E-4F, 8.1E-4F};
	/** 1.7.10's factors for the same levels. */
	private static final float[] FATIGUE_1_7_10 = {0.8F, 0.6F, 0.4F, 0.2F, 0.0F, 0.0F};
	/** Where the sounds of attacking and putting on armor start, as the game names them. */
	private static final String ATTACK_SOUNDS = "entity.player.attack.";
	private static final String ARMOR_SOUNDS = "item.armor.equip_";
	/** Ticks of holding attack on dirt, which breaks by hand in 15. */
	private static final int MINING_TICKS = 30;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			// Dry farmland turns to dirt on a random tick, so a course could change while it is measured.
			server.runCommand("gamerule random_tick_speed 0");
			check(server.computeOnServer(minecraft -> minecraft.getGameRules().get(GameRules.RANDOM_TICK_SPEED)) == 0,
					"random ticks should be off");
			BlockPos base = TestSupport.feet(context);

			checkLadder(context, server, base);
			checkLilyPad(context, server, base);
			checkFarmland(context, server, base);
			checkPane(context, server, base);
			checkEndPortalFrame(context, server, base);
			checkBrewingStand(context, server, base);
			checkCauldron(context, server, base);
			checkHopper(context, server, base);
			checkAnvil(context, server, base);
			BlockPos spot = BlockScenarios.spot(server, base, 9);
			checkCarpetAndCake(context, server, spot);
			checkOutlines(context, server, BlockScenarios.spot(server, base, 9));
			checkBucketAim(context, server, BlockScenarios.spot(server, base, 9));
			spot = BlockScenarios.spot(server, base, 9);
			checkMiningFatigue(context, server, spot);
			checkClickPrecision(context, server, spot);
			checkAttackSounds(context, server, BlockScenarios.spot(server, base, 10));
			checkArmorSounds(context, server);
			checkMiningWhileUsing(context, server, BlockScenarios.spot(server, base, 10));
		}
		TestSupport.resetConfig(context);
	}

	/** Where water ends up that is used on grass in front of open ground: before the grass now, and behind it in 1.8.9. */
	private static void checkBucketAim(final ClientGameTestContext context, final TestServerContext server, final BlockPos grass) {
		String current = BlockScenarios.pourOnGrass(context, server, grass);
		setVersion(context, Features.BUCKET_AIM, GameVersion.V1_8_9);
		String old = BlockScenarios.pourOnGrass(context, server, grass);
		setVersion(context, Features.BUCKET_AIM, GameVersion.CURRENT);
		LOGGER.info("How far behind grass a bucket pours on the server and the client, current: {}; 1.8.9: {}", current, old);
		check(current.equals("-1 -1") && old.equals("1 1"), "a bucket should pour before the grass now and behind it with 1.8.9, but did at "
				+ current + " and " + old);
	}

	private static void checkLadder(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos ladder = BlockScenarios.spot(server, base, 0);
		fill(server, ladder.east(), ladder.east().above(2), "minecraft:stone");
		fill(server, ladder.above(), ladder.above(2), "minecraft:ladder[facing=west]");
		measure(context, server, Features.LADDER_SHAPE, "a ladder facing west",
				() -> BlockScenarios.place(context, server, ladder, "minecraft:ladder[facing=west]"),
				Block.box(13.0, 0.0, 0.0, 16.0, 16.0, 16.0), Block.box(13.0, 0.0, 0.0, 16.0, 16.0, 16.0),
				Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0), Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0));

		double current = BlockScenarios.intoLadder(context, server, ladder);
		setVersion(context, Features.LADDER_SHAPE, GameVersion.V1_8_9);
		double old = BlockScenarios.intoLadder(context, server, ladder);
		setVersion(context, Features.LADDER_SHAPE, GameVersion.CURRENT);
		LOGGER.info("How far into the ladder's block walking into it gets the box, current and 1.8.9: {} and {}", current, old);
		checkClose(current, 13.0 / 16.0, "how far walking into the current ladder gets the box");
		checkClose(old, 14.0 / 16.0, "how far walking into 1.8.9's ladder gets the box");
	}

	private static void checkLilyPad(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos pad = BlockScenarios.spot(server, base, 1);
		fill(server, pad.below(), pad.below(), "minecraft:water");
		VoxelShape current = Block.column(14.0, 0.0, 1.5);
		VoxelShape old = Block.column(16.0, 0.0, 0.25);
		measure(context, server, Features.LILY_PAD_SHAPE, "a lily pad", () -> BlockScenarios.place(context, server, pad,
				"minecraft:lily_pad"), current, current, old, old);

		VoxelShape currentBoat = BlockScenarios.forBoat(server, pad);
		setVersion(context, Features.LILY_PAD_SHAPE, GameVersion.V1_8_9);
		VoxelShape oldBoat = BlockScenarios.forBoat(server, pad);
		setVersion(context, Features.LILY_PAD_SHAPE, GameVersion.CURRENT);
		LOGGER.info("A lily pad's collision for a boat, current and 1.8.9: {} and {}", currentBoat, oldBoat);
		check(same(currentBoat, current), "with the current shape a lily pad should collide with a boat, but " + currentBoat);
		check(oldBoat.isEmpty(), "with 1.8.9's shape a lily pad should not collide with a boat, but " + oldBoat);
	}

	private static void checkFarmland(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos farmland = BlockScenarios.spot(server, base, 2);
		VoxelShape top = Block.column(16.0, 0.0, 15.0);
		measure(context, server, Features.FARMLAND_SHAPE, "farmland", () -> BlockScenarios.place(context, server, farmland,
				"minecraft:farmland"), top, top, Shapes.block(), top);

		double current = BlockScenarios.standingHeight(context, server, farmland);
		setVersion(context, Features.FARMLAND_SHAPE, GameVersion.V1_8_9);
		double old = BlockScenarios.standingHeight(context, server, farmland);
		setVersion(context, Features.FARMLAND_SHAPE, GameVersion.CURRENT);
		LOGGER.info("Height of the feet on farmland, current and 1.8.9: {} and {}", current, old);
		checkClose(current, 15.0 / 16.0, "the height of the feet on the current farmland");
		checkClose(old, 1.0, "the height of the feet on 1.8.9's farmland");
	}

	private static void checkCarpetAndCake(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		VoxelShape carpet = Block.column(16.0, 0.0, 1.0);
		measure(context, server, Features.CARPET_SHAPE, GameVersion.V1_7_10, "a carpet",
				() -> BlockScenarios.place(context, server, spot, "minecraft:white_carpet"), carpet, carpet, Shapes.empty(), carpet);
		double current = BlockScenarios.standingHeight(context, server, spot);
		setVersion(context, Features.CARPET_SHAPE, GameVersion.V1_7_10);
		double old = BlockScenarios.standingHeight(context, server, spot);
		setVersion(context, Features.CARPET_SHAPE, GameVersion.CURRENT);
		LOGGER.info("Height of the feet on a carpet, current and 1.7.10: {} and {}", current, old);
		checkClose(current, 1.0 / 16.0, "the height of the feet on the current carpet");
		checkClose(old, 0.0, "the height of the feet on 1.7.10's carpet");

		VoxelShape cake = Block.box(5.0, 0.0, 1.0, 15.0, 8.0, 15.0);
		measure(context, server, Features.CARPET_SHAPE, GameVersion.V1_7_10, "a cake with two bites taken",
				() -> BlockScenarios.place(context, server, spot, "minecraft:cake[bites=2]"), cake, cake,
				Block.box(5.0, 0.0, 1.0, 15.0, 7.0, 15.0), cake);
	}

	private static void checkPane(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos pane = BlockScenarios.spot(server, base, 3);
		VoxelShape post = Block.column(2.0, 0.0, 16.0);
		measure(context, server, Features.PANE_SHAPE, "a glass pane that connects to nothing",
				() -> BlockScenarios.place(context, server, pane, "minecraft:glass_pane"), post, post, LONE_PANE_1_8_9,
				Shapes.block());

		double current = BlockScenarios.pastLonePane(context, server, pane);
		setVersion(context, Features.PANE_SHAPE, GameVersion.V1_8_9);
		double old = BlockScenarios.pastLonePane(context, server, pane);
		setVersion(context, Features.PANE_SHAPE, GameVersion.CURRENT);
		LOGGER.info("How far east of a lone pane walking past it gets the player, current and 1.8.9: {} and {}", current, old);
		check(current > 1.5, "the current lone pane should let the player walk past it, but the player only got to " + current);
		checkClose(old, 7.0 / 16.0 - 0.3, "where 1.8.9's lone pane, a cross, stops the player's center");
	}

	private static void checkEndPortalFrame(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		BlockPos frame = BlockScenarios.spot(server, base, 4);
		VoxelShape body = Block.column(16.0, 0.0, 13.0);
		VoxelShape current = Shapes.or(body, Block.column(8.0, 13.0, 16.0));
		measure(context, server, Features.END_PORTAL_FRAME_SHAPE, "an end portal frame with an eye",
				() -> BlockScenarios.place(context, server, frame, "minecraft:end_portal_frame[eye=true,facing=north]"),
				current, current, Shapes.or(body, Block.column(6.0, 13.0, 16.0)), body);
	}

	private static void checkBrewingStand(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		String block = "minecraft:brewing_stand";
		BlockPos stand = BlockScenarios.spot(server, base, 5);
		VoxelShape current = BlockScenarios.currentShape(context, block);
		measure(context, server, Features.BREWING_STAND_SHAPE, "a brewing stand", () -> BlockScenarios.place(context, server,
				stand, block), current, current, BREWING_STAND_1_8_9, Block.column(16.0, 0.0, 2.0));
	}

	private static void checkCauldron(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		String block = "minecraft:cauldron";
		BlockPos cauldron = BlockScenarios.spot(server, base, 6);
		VoxelShape current = BlockScenarios.currentShape(context, block);
		measure(context, server, Features.CAULDRON_SHAPE, "a cauldron", () -> BlockScenarios.place(context, server, cauldron,
				block), current, current, CAULDRON_1_8_9, Shapes.block());
		checkStanding(context, server, cauldron, Features.CAULDRON_SHAPE, "inside a cauldron", 4.0 / 16.0, 5.0 / 16.0);
	}

	private static void checkHopper(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		String block = "minecraft:hopper[facing=down]";
		BlockPos hopper = BlockScenarios.spot(server, base, 7);
		VoxelShape current = BlockScenarios.currentShape(context, block);
		measure(context, server, Features.HOPPER_SHAPE, "a hopper", () -> BlockScenarios.place(context, server, hopper, block),
				current, current, HOPPER_1_8_9, Shapes.block());
		checkStanding(context, server, hopper, Features.HOPPER_SHAPE, "inside a hopper", 11.0 / 16.0, 10.0 / 16.0);
	}

	private static void checkAnvil(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		String block = "minecraft:anvil[facing=north]";
		BlockPos anvil = BlockScenarios.spot(server, base, 8);
		VoxelShape current = BlockScenarios.currentShape(context, block);
		VoxelShape old = Block.box(2.0, 0.0, 0.0, 14.0, 16.0, 16.0);
		measure(context, server, Features.ANVIL_SHAPE, "an anvil facing north", () -> BlockScenarios.place(context, server,
				anvil, block), current, current, old, old);
	}

	/**
	 * The outlines that changed while the collision did not: each block's with the current version and with 1.8.9's, and a
	 * look at a point that only one of the two covers.
	 */
	private static void checkOutlines(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		checkOutlines(context, server, spot, Features.CROP_OUTLINE, OutlineScenarios.CROPS);
		checkAim(context, server, spot, Features.CROP_OUTLINE, OutlineScenarios.CROPS.get(1), true, 8.0, 10.0, 8.0);
		checkOutlines(context, server, spot, Features.FENCE_OUTLINE, OutlineScenarios.FENCES);
		checkAim(context, server, spot, Features.FENCE_OUTLINE, OutlineScenarios.FENCES.getFirst(), false, 4.0, 1.0, 3.0);
		checkOutlines(context, server, spot, Features.WIRE_OUTLINE, OutlineScenarios.WIRE);
		checkAim(context, server, spot, Features.WIRE_OUTLINE, OutlineScenarios.WIRE.getFirst(), false, 1.5, 0.5, 1.5);
		checkOutlines(context, server, spot, Features.SMALL_OUTLINE, OutlineScenarios.SMALL);
		checkAim(context, server, spot, Features.SMALL_OUTLINE, OutlineScenarios.SMALL.get(10), false, 8.0, 9.0, 8.0);
		checkStairs(context, server, spot);
	}

	private static void checkOutlines(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final Feature feature, final List<OutlineScenarios.Case> cases) {
		for (OutlineScenarios.Case block : cases) {
			OutlineScenarios.place(context, server, spot, block);
			VoxelShape vanilla = BlockScenarios.read(context, server, spot).clientOutline();
			OutlineScenarios.Aimed current = OutlineScenarios.aimed(context, server, spot);
			setVersion(context, feature, GameVersion.V1_8_9);
			OutlineScenarios.Aimed old = OutlineScenarios.aimed(context, server, spot);
			setVersion(context, feature, GameVersion.CURRENT);
			LOGGER.info("What a look meets of {}{}, current and 1.8.9: {} and {}", block.block(), block.inAir() ? " in the air" : "",
					current, old);
			check(same(vanilla, block.old()) == block.inAir(), "only the outline of a block in the air should be as in 1.8.9, but "
					+ block + " has " + vanilla);
			check(same(current.client(), vanilla) && same(current.server(), vanilla), "with the current version a look should "
					+ "meet the outline of " + block + " as it is, " + vanilla + ", but meets " + current);
			check(same(old.client(), block.old()) && same(old.server(), block.old()), "with 1.8.9's version a look should meet "
					+ block + ", but meets " + old);
		}
	}

	/** Looks at a point of {@code block} that only its current outline covers, if {@code onlyCurrent}, or else only 1.8.9's. */
	private static void checkAim(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final Feature feature, final OutlineScenarios.Case block, final boolean onlyCurrent, final double x, final double y,
			final double z) {
		OutlineScenarios.place(context, server, spot, block);
		VoxelShape vanilla = BlockScenarios.read(context, server, spot).clientOutline();
		OutlineScenarios.Look current = OutlineScenarios.look(context, server, spot, x, y, z);
		setVersion(context, feature, GameVersion.V1_8_9);
		OutlineScenarios.Look old = OutlineScenarios.look(context, server, spot, x, y, z);
		setVersion(context, feature, GameVersion.CURRENT);
		LOGGER.info("Looking at {} {} {} of {}, current and 1.8.9: {} and {}", x, y, z, block.block(), current, old);
		check(current.target() == onlyCurrent && same(current.drawn(), onlyCurrent ? vanilla : Shapes.empty()),
				"with the current version the crosshair should " + (onlyCurrent ? "" : "not ") + "be on " + block + ", but " + current);
		check(old.target() != onlyCurrent && same(old.drawn(), onlyCurrent ? Shapes.empty() : block.old()),
				"with 1.8.9's version the crosshair should " + (onlyCurrent ? "not " : "") + "be on " + block + ", but " + old);
	}

	/** Stairs are aimed at as they look in both versions; only the outline drawn differs. */
	private static void checkStairs(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		OutlineScenarios.place(context, server, spot,
				new OutlineScenarios.Case("oak_stairs[facing=east]", false, Shapes.block()));
		VoxelShape vanilla = BlockScenarios.read(context, server, spot).clientOutline();
		OutlineScenarios.Look current = OutlineScenarios.look(context, server, spot, 4.0, 8.0, 8.0);
		setVersion(context, Features.STAIR_OUTLINE, GameVersion.V1_8_9);
		OutlineScenarios.Look old = OutlineScenarios.look(context, server, spot, 4.0, 8.0, 8.0);
		OutlineScenarios.Aimed oldAimed = OutlineScenarios.aimed(context, server, spot);
		VoxelShape oldCollision = BlockScenarios.read(context, server, spot).clientCollision();
		setVersion(context, Features.STAIR_OUTLINE, GameVersion.CURRENT);
		LOGGER.info("Looking at stairs, current and 1.8.9: {} and {}, where a look meets {}", current, old, oldAimed);
		check(current.target() && same(current.drawn(), vanilla), "the current outline of stairs should be " + vanilla + ", but "
				+ current);
		check(old.target() && same(old.drawn(), Shapes.block()), "1.8.9's outline of stairs should be the whole block, but " + old);
		check(same(oldAimed.client(), vanilla) && same(oldAimed.server(), vanilla) && same(oldCollision, vanilla),
				"with 1.8.9's outline a look and a collision should still meet the stairs as they look, but " + oldAimed
						+ " and " + oldCollision);
		fill(server, spot, spot, "minecraft:air");
	}

	private static void checkMiningFatigue(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		BlockScenarios.Fatigue current = BlockScenarios.fatigued(context, server, spot);
		setVersion(context, Features.MINING_FATIGUE, GameVersion.V1_8_9);
		BlockScenarios.Fatigue old = BlockScenarios.fatigued(context, server, spot);
		setVersion(context, Features.MINING_FATIGUE, GameVersion.V1_7_10);
		BlockScenarios.Fatigue oldest = BlockScenarios.fatigued(context, server, spot);
		setVersion(context, Features.MINING_FATIGUE, GameVersion.CURRENT);
		LOGGER.info("Speeds of breaking stone by hand with Mining Fatigue I to VI, current on the client and the server: {} "
				+ "and {}; 1.8.9: {} and {}; 1.7.10: {} and {}", Arrays.toString(current.client()),
				Arrays.toString(current.server()), Arrays.toString(old.client()), Arrays.toString(old.server()),
				Arrays.toString(oldest.client()), Arrays.toString(oldest.server()));
		for (int amplifier = 0; amplifier < BlockScenarios.FATIGUE_LEVELS; amplifier++) {
			String level = "Mining Fatigue " + (amplifier + 1);
			double now = (float) Math.pow(0.3, amplifier + 1);
			checkClose(current.client()[amplifier], now, "the client's breaking speed with the current " + level);
			checkClose(current.server()[amplifier], now, "the server's breaking speed with the current " + level);
			checkClose(old.client()[amplifier], FATIGUE_1_8_9[amplifier], "the client's breaking speed with 1.8.9's " + level);
			checkClose(old.server()[amplifier], FATIGUE_1_8_9[amplifier], "the server's breaking speed with 1.8.9's " + level);
			checkClose(oldest.client()[amplifier], FATIGUE_1_7_10[amplifier], "the client's breaking speed with 1.7.10's " + level);
			checkClose(oldest.server()[amplifier], FATIGUE_1_7_10[amplifier], "the server's breaking speed with 1.7.10's " + level);
		}
	}

	private static void checkClickPrecision(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		BlockScenarios.Slab current = BlockScenarios.slabOnSide(context, server, spot);
		setVersion(context, Features.CLICK_PRECISION, GameVersion.V1_8_9);
		BlockScenarios.Slab old = BlockScenarios.slabOnSide(context, server, spot);
		setVersion(context, Features.CLICK_PRECISION, GameVersion.CURRENT);
		LOGGER.info("The half of a slab placed by a click 0.53 up a block's side, current and 1.8.9: {} and {}", current, old);
		check(current.server() == SlabType.TOP && current.client() == SlabType.TOP,
				"with the exact click the slab should go to the top half on both sides, but " + current);
		check(old.server() == SlabType.BOTTOM && old.client() == SlabType.BOTTOM,
				"with the click in sixteenths the slab should go to the bottom half on both sides, but " + old);
	}

	private static void checkAttackSounds(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		CombatScenarios.setUp(context, server, spot);
		Set<Identifier> current;
		Set<Identifier> old;
		try {
			current = BlockScenarios.soundsDuring(context, server, () -> CombatScenarios.plainHit(context, server));
			setVersion(context, Features.ATTACK_SOUNDS, GameVersion.V1_8_9);
			old = BlockScenarios.soundsDuring(context, server, () -> CombatScenarios.plainHit(context, server));
			setVersion(context, Features.ATTACK_SOUNDS, GameVersion.CURRENT);
		} finally {
			CombatScenarios.remove(server, CombatScenarios.TARGET);
			CombatScenarios.holdItem(context, server, "minecraft:air");
		}
		LOGGER.info("Sounds of a full-strength hit with an iron sword, current and 1.8.9: {} and {}", current, old);
		// A full-strength sword hit from the ground sweeps, which plays the sweeping sound in place of the strong one.
		check(current.contains(SoundEvents.PLAYER_ATTACK_SWEEP.location()),
				"with the current sounds a full-strength sword hit should sound sweeping, but the client played " + current);
		check(old.stream().noneMatch(id -> id.getPath().startsWith(ATTACK_SOUNDS)),
				"with 1.8.9's sounds a hit should play no attack sound, but the client played " + old);
	}

	private static void checkArmorSounds(final ClientGameTestContext context, final TestServerContext server) {
		Set<Identifier> current = BlockScenarios.soundsDuring(context, server, () -> putOnChestplate(context, server));
		setVersion(context, Features.ARMOR_SOUNDS, GameVersion.V1_8_9);
		Set<Identifier> old = BlockScenarios.soundsDuring(context, server, () -> putOnChestplate(context, server));
		setVersion(context, Features.ARMOR_SOUNDS, GameVersion.CURRENT);
		LOGGER.info("Sounds of putting on an iron chestplate, current and 1.8.9: {} and {}", current, old);
		check(current.contains(SoundEvents.ARMOR_EQUIP_IRON.value().location()),
				"with the current sounds putting on iron armor should sound, but the client played " + current);
		check(old.stream().noneMatch(id -> id.getPath().startsWith(ARMOR_SOUNDS)),
				"with 1.8.9's sounds putting on armor should be silent, but the client played " + old);
	}

	private static void checkMiningWhileUsing(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot) {
		BlockScenarios.UseAndMine current = BlockScenarios.useAndMine(context, server, spot, MINING_TICKS);
		setVersion(context, Features.MINING_WHILE_USING, GameVersion.V1_7_10);
		BlockScenarios.UseAndMine old = BlockScenarios.useAndMine(context, server, spot, MINING_TICKS);
		BlockScenarios.MineAndUse oldUse = BlockScenarios.mineAndUse(context, server, spot);
		setVersion(context, Features.MINING_WHILE_USING, GameVersion.CURRENT);
		BlockScenarios.MineAndUse currentUse = BlockScenarios.mineAndUse(context, server, spot);
		LOGGER.info("Holding attack on dirt with a raised shield, current and 1.7.10: {} and {}", current, old);
		check(!current.broken() && !current.swung(), "with the current rule holding attack during an item's use should "
				+ "neither mine nor swing, but " + current);
		check(old.broken() && old.swung(), "with 1.7.10's rule holding attack during an item's use should mine the dirt and "
				+ "swing the arm, but " + old);
		LOGGER.info("Holding use with a shield while mining obsidian, current and 1.7.10: {} and {}", currentUse, oldUse);
		check(!currentUse.using() && currentUse.destroying(), "with the current rule the shield should not be raised while "
				+ "mining, but " + currentUse);
		check(oldUse.using() && oldUse.destroying() && oldUse.swung(), "with 1.7.10's rule the shield should be raised while "
				+ "the obsidian is still being mined with a swinging arm, but " + oldUse);
	}

	/** Puts an iron chestplate on the player, which the server plays the sound of, and takes it off again. */
	private static void putOnChestplate(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("item replace entity @p armor.chest with minecraft:iron_chestplate");
		context.waitTicks(2);
		CombatScenarios.takeOffArmor(context, server);
	}

	/** Checks where the player's feet end up standing on or in a block with the current version and with 1.8.9's. */
	private static void checkStanding(final ClientGameTestContext context, final TestServerContext server, final BlockPos block,
			final Feature feature, final String where, final double current, final double old) {
		double currentHeight = BlockScenarios.standingHeight(context, server, block);
		setVersion(context, feature, GameVersion.V1_8_9);
		double oldHeight = BlockScenarios.standingHeight(context, server, block);
		setVersion(context, feature, GameVersion.CURRENT);
		LOGGER.info("Height of the feet {}, current and 1.8.9: {} and {}", where, currentHeight, oldHeight);
		checkClose(currentHeight, current, "the height of the feet " + where + " with the current shape");
		checkClose(oldHeight, old, "the height of the feet " + where + " with 1.8.9's shape");
	}

	/** A box the whole block wide up to {@code floor} sixteenths, with walls 2/16 thick up to the top on every side. */
	private static VoxelShape walledBox(final double floor) {
		return Shapes.or(Block.column(16.0, 0.0, floor), Block.box(0.0, 0.0, 0.0, 2.0, 16.0, 16.0),
				Block.box(14.0, 0.0, 0.0, 16.0, 16.0, 16.0), Block.box(0.0, 0.0, 0.0, 16.0, 16.0, 2.0),
				Block.box(0.0, 0.0, 14.0, 16.0, 16.0, 16.0));
	}

	/**
	 * Measures a block's shapes with the current version and with 1.8.9's, and checks the collision on both sides and
	 * the outline against the expected ones.
	 */
	private static void measure(final ClientGameTestContext context, final TestServerContext server, final Feature feature,
			final String block, final Supplier<BlockScenarios.Shapes> shapes, final VoxelShape currentCollision,
			final VoxelShape currentOutline, final VoxelShape oldCollision, final VoxelShape oldOutline) {
		measure(context, server, feature, GameVersion.V1_8_9, block, shapes, currentCollision, currentOutline, oldCollision,
				oldOutline);
	}

	private static void measure(final ClientGameTestContext context, final TestServerContext server, final Feature feature,
			final GameVersion version, final String block, final Supplier<BlockScenarios.Shapes> shapes,
			final VoxelShape currentCollision, final VoxelShape currentOutline, final VoxelShape oldCollision,
			final VoxelShape oldOutline) {
		BlockScenarios.Shapes current = shapes.get();
		LOGGER.info("Shapes of {} with the current version: {}", block, current);
		checkShapes(current, currentCollision, currentOutline, block + " with the current version");

		setVersion(context, feature, version);
		BlockScenarios.Shapes old = shapes.get();
		LOGGER.info("Shapes of {} with {}: {}", block, version.id(), old);
		checkShapes(old, oldCollision, oldOutline, block + " with " + version.id());
		setVersion(context, feature, GameVersion.CURRENT);
	}

	private static void checkShapes(final BlockScenarios.Shapes shapes, final VoxelShape collision, final VoxelShape outline,
			final String situation) {
		check(same(shapes.clientCollision(), collision), "the client's collision of " + situation + " should be " + collision
				+ ", but is " + shapes.clientCollision());
		check(same(shapes.serverCollision(), collision), "the server's collision of " + situation + " should be " + collision
				+ ", but is " + shapes.serverCollision());
		check(same(shapes.clientOutline(), outline), "the outline of " + situation + " should be " + outline + ", but is "
				+ shapes.clientOutline());
	}

	/** Whether two shapes cover the same space. */
	static boolean same(final VoxelShape first, final VoxelShape second) {
		return !Shapes.joinIsNotEmpty(first, second, BooleanOp.NOT_SAME);
	}
}
