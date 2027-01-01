package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractSignEditScreen;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerCommandPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Measures rules of the survival game that 1.8.9 had differently, on both sides, each in both of its versions. */
@SuppressWarnings("UnstableApiUsage")
public final class VersionOlderRulesGameTest implements FabricClientGameTest {
	private static final int PEARLS = 16;
	private static final int THROWING_TICKS = 45;
	private static final int FALLING_TICKS = 40;
	private static final double FALL = 13.5;
	private static final double HEALTH = 1000.0;
	private static final double BED_HEIGHT = 0.5625;
	private static final int ORBS = 200;
	private static final int SETTLE_TICKS = 10;
	private static final String DARK_ROOM_WALL = "minecraft:stone";
	private static final String LONG_TEXT = "x".repeat(150);

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("difficulty normal");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule natural_health_regeneration false");
			server.runCommand("time set noon");
			BlockPos base = TestSupport.feet(context);

			checkTrapdoors(context, server, base.south(8));
			checkPearls(context, server, base);
			checkFalls(context, server, base.east(6));
			checkBounces(context, server, base.east(12));
			checkBed(context, server, base.west(6));
			checkLight(context, server, base.west(12));
			checkOrbs(context, server, base.north(14));
			checkSigns(context, server, base.south(4));
			checkChat(context, server);
		}
		TestSupport.resetConfig(context);
	}

	/** A ladder of three blocks with an open trapdoor above it, on a wall of four blocks. */
	private static void checkTrapdoors(final ClientGameTestContext context, final TestServerContext server, final BlockPos foot) {
		server.runCommand("gamemode survival @a");
		compare(context, Features.TRAPDOOR_LADDER, "whether a player gets past a trapdoor on the ladder's side, and past one on the other",
				() -> climbs(context, server, foot, "north") + " " + climbs(context, server, foot, "south"), "false false", "true false");
	}

	private static boolean climbs(final ClientGameTestContext context, final TestServerContext server, final BlockPos foot, final String trapdoor) {
		fill(server, foot.south(), foot.south().above(3), "minecraft:stone");
		fill(server, foot, foot.above(2), "minecraft:ladder[facing=north]");
		fill(server, foot.above(3), foot.above(3), "minecraft:oak_trapdoor[open=true,facing=" + trapdoor + "]");
		teleport(context, server, Vec3.atBottomCenterOf(foot), 0.0F);
		context.getInput().holdKey(options -> options.keyUp);
		double highest = 0.0;
		for (int tick = 0; tick < 60; tick++) {
			context.waitTick();
			highest = Math.max(highest, context.computeOnClient(client -> client.player.getY()) - foot.getY());
		}
		context.getInput().releaseKey(options -> options.keyUp);
		LOGGER.info("The player climbed {} blocks with a trapdoor to the {}", highest, trapdoor);
		teleport(context, server, Vec3.atBottomCenterOf(foot.north(3)), 0.0F);
		fill(server, foot.above(3), foot.above(3), "minecraft:air");
		fill(server, foot, foot.south().above(3), "minecraft:air");
		return highest > 3.9;
	}

	private static void checkPearls(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %d %d %d 0 -90", base.getX(), base.getY(), base.getZ()));
		context.waitFor(client -> client.player.getXRot() == -90.0F);
		for (String mode : new String[] {"survival", "creative"}) {
			server.runCommand("gamemode " + mode + " @a");
			boolean isSurvival = mode.equals("survival");
			compare(context, Features.PEARL_COOLDOWN, "how many pearls fly after holding the button for 45 ticks in " + mode + ", and are left on both sides",
					() -> throwPearls(context, server), isSurvival ? "12, 4 4" : "0, 16 16", isSurvival ? "3, 13 13" : "3, 16 16");
		}
		server.runCommand("gamemode survival @a");
		// A client without the mod starts the cooldown itself.
		compare(context, Features.PEARL_COOLDOWN, "whether a client that has started the cooldown itself still has it after the server's throw", () -> {
			CombatScenarios.holdItem(context, server, "minecraft:ender_pearl");
			context.waitFor(client -> client.player.getMainHandItem().is(Items.ENDER_PEARL));
			server.runOnServer(minecraft -> CombatScenarios.player(minecraft).getCooldowns()
					.removeCooldown(CombatScenarios.player(minecraft).getCooldowns().getCooldownGroup(Items.ENDER_PEARL.getDefaultInstance())));
			waitForServer(context, server, SETTLE_TICKS);
			context.runOnClient(client -> client.player.getCooldowns().addCooldown(client.player.getMainHandItem(), 1000));
			server.runOnServer(minecraft -> {
				ServerPlayer player = CombatScenarios.player(minecraft);
				check(player.gameMode.useItem(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND).consumesAction(),
						"the server should throw the pearl");
			});
			// The server starts a shorter one itself.
			waitForServer(context, server, 5);
			boolean isWaiting = context.computeOnClient(client -> client.player.getCooldowns().isOnCooldown(Items.ENDER_PEARL.getDefaultInstance()));
			server.computeOnServer(minecraft -> removePearls(minecraft.overworld()));
			return String.valueOf(isWaiting);
		}, "false", "true");
		CombatScenarios.holdItem(context, server, "minecraft:air");
	}

	private static String throwPearls(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.holdItem(context, server, "minecraft:ender_pearl " + PEARLS);
		context.waitFor(client -> client.player.getMainHandItem().is(Items.ENDER_PEARL) && client.player.getMainHandItem().getCount() == PEARLS);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(THROWING_TICKS);
		context.getInput().releaseKey(options -> options.keyUse);
		waitForServer(context, server, SETTLE_TICKS);
		int flying = server.computeOnServer(minecraft -> removePearls(minecraft.overworld()));
		int onServer = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).getMainHandItem().getCount());
		int onClient = context.computeOnClient(client -> client.player.getMainHandItem().getCount());
		context.waitTicks(20);
		return flying + ", " + onServer + " " + onClient;
	}

	private static int removePearls(final ServerLevel level) {
		List<? extends ThrownEnderpearl> pearls = level.getEntities(EntityTypeTest.forClass(ThrownEnderpearl.class), pearl -> true);
		pearls.forEach(ThrownEnderpearl::discard);
		return pearls.size();
	}

	private static void checkFalls(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		compare(context, Features.SOFT_LANDING, "what a cow loses by falling 13.5 blocks onto stone, a hay bale, and a bed", () -> {
			List<Cow> cows = server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				List<Cow> fallen = new ArrayList<>();
				for (String block : new String[] {"stone", "hay", "bed"}) {
					BlockPos pos = spot.south(4 * fallen.size());
					level.setBlock(pos, block.equals("stone") ? Blocks.STONE.defaultBlockState() : block.equals("hay") ? Blocks.HAY_BLOCK.defaultBlockState()
							: Blocks.BED.red().defaultBlockState(), 18);
					double top = pos.getY() + (block.equals("bed") ? BED_HEIGHT : 1.0);
					Cow cow = new Cow(EntityTypes.COW, level);
					cow.setPos(pos.getX() + 0.5, top + FALL, pos.getZ() + 0.5);
					cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
					cow.setHealth((float) HEALTH);
					level.addFreshEntity(cow);
					fallen.add(cow);
				}
				return fallen;
			});
			waitForServer(context, server, FALLING_TICKS);
			return server.computeOnServer(minecraft -> cows.stream().map(cow -> {
				minecraft.overworld().removeBlock(cow.getOnPos(), false);
				cow.discard();
				return String.format(Locale.ROOT, "%.0f", HEALTH - cow.getHealth());
			}).collect(Collectors.joining(" ")));
		}, "10 10 10", "10 2 3");
		fill(server, spot, spot.south(8), "minecraft:air");
	}

	private static void checkBounces(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		compare(context, Features.BED_BOUNCE, "how high a player, one who sneaks, a cow, and a dropped item bounce off a bed after 5 blocks",
				() -> String.format(Locale.ROOT, "%.3f %.3f %.3f %.3f",
						FluidScenarios.bounce(context, server, spot, "minecraft:red_bed", BED_HEIGHT, 5.0, false),
						FluidScenarios.bounce(context, server, spot, "minecraft:red_bed", BED_HEIGHT, 5.0, true),
						EntityScenarios.bounce(server, spot, Blocks.BED.red().defaultBlockState(), 5.0, level -> new Cow(EntityTypes.COW, level)),
						EntityScenarios.bounce(server, spot, Blocks.BED.red().defaultBlockState(), 5.0, VersionEntitiesGameTest::apple)),
				"0.000 0.000 0.000 0.000", "2.036 0.000 2.036 1.190");
	}

	/** Clicks a bed by day, and sleeps in it until something hurts the player, the button gets them up, and the morning comes. */
	private static void checkBed(final ClientGameTestContext context, final TestServerContext server, final BlockPos foot) {
		server.runCommand("gamemode survival @a");
		BlockPos head = foot.south();
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:red_bed[facing=south,part=foot] strict", foot.getX(), foot.getY(), foot.getZ()));
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:red_bed[facing=south,part=head] strict", head.getX(), head.getY(), head.getZ()));
		teleport(context, server, Vec3.atBottomCenterOf(foot.east()), 90.0F);
		compare(context, Features.BED_SPAWN, "whether a bed becomes the place to respawn with a click by day, and for one who is hurt in it, gets up, and "
				+ "sleeps until the morning, and how often the chat tells of it", () -> {
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			server.runCommand("time set noon");
			waitForServer(context, server, SETTLE_TICKS);
			String results = "" + clickBed(context, server, foot, head, () -> waitForServer(context, server, SETTLE_TICKS));
			server.runCommand("time set midnight");
			waitForServer(context, server, SETTLE_TICKS);
			results += " " + clickBed(context, server, foot, head, () -> {
				waitToSleep(context);
				server.runOnServer(minecraft -> {
					ServerPlayer player = CombatScenarios.player(minecraft);
					check(player.hurtServer(player.level(), player.damageSources().cactus(), 1.0F), "the sleeping player should be hurt");
				});
			});
			results += " " + clickBed(context, server, foot, head, () -> {
				waitToSleep(context);
				context.runOnClient(client -> client.player.connection.send(
						new ServerboundPlayerCommandPacket(client.player, ServerboundPlayerCommandPacket.Action.STOP_SLEEPING)));
			});
			results += " " + clickBed(context, server, foot, head, () -> waitToSleep(context));
			return results + ", " + chat(context).stream().filter(line -> line.contains("Respawn point set")).count();
		}, "false false true true, 0", "true true true true, 4");
		server.runOnServer(minecraft -> CombatScenarios.player(minecraft).setRespawnPosition(null, false));
		server.runCommand("time set noon");
		fill(server, foot, head, "minecraft:air");
	}

	private static void waitToSleep(final ClientGameTestContext context) {
		context.waitFor(client -> client.player.isSleeping());
		context.waitTicks(SETTLE_TICKS);
	}

	/** Returns whether the bed is the player's place to respawn once they no longer sleep in it. */
	private static boolean clickBed(final ClientGameTestContext context, final TestServerContext server, final BlockPos foot, final BlockPos head,
			final Runnable action) {
		server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			player.setRespawnPosition(null, false);
			player.setHealth(player.getMaxHealth());
			player.damageCooldownTime = 0;
		});
		click(context, foot);
		action.run();
		context.waitFor(client -> !client.player.isSleeping(), 200);
		waitForServer(context, server, SETTLE_TICKS);
		return server.computeOnServer(minecraft -> {
			ServerPlayer.RespawnConfig place = CombatScenarios.player(minecraft).getRespawnConfig();
			check(place == null || place.respawnData().pos().equals(head), "the place to respawn should be the bed, but is " + place);
			return place != null;
		});
	}

	private static void click(final ClientGameTestContext context, final BlockPos pos) {
		context.runOnClient(client -> client.gameMode.useItemOn(client.player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false)));
	}

	/** The levels of light from blocks in which a monster could appear in a dark room. */
	private static void checkLight(final ClientGameTestContext context, final TestServerContext server, final BlockPos room) {
		fill(server, room.offset(-1, 0, -1), room.offset(1, 2, 1), DARK_ROOM_WALL);
		compare(context, Features.SPAWN_DARK, "the light in which monsters can spawn", () -> {
			List<String> levels = new ArrayList<>();
			for (int light = 0; light <= 9; light++) {
				fill(server, room.above(), room.above(), light == 0 ? "minecraft:air" : "minecraft:light[level=" + light + "]");
				waitForServer(context, server, SETTLE_TICKS);
				if (server.computeOnServer(minecraft -> {
					RandomSource random = RandomSource.create(1L);
					for (int i = 0; i < 1000; i++) {
						if (Monster.isDarkEnoughToSpawn(minecraft.overworld(), room.above(), random)) {
							return true;
						}
					}
					return false;
				})) {
					levels.add(String.valueOf(light));
				}
			}
			return String.join(" ", levels);
		}, "0 1 2 3 4 5 6 7", "0");
		fill(server, room.offset(-1, 0, -1), room.offset(1, 2, 1), "minecraft:air");
	}

	private static void checkOrbs(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		server.runCommand("gamemode spectator @a");
		compare(context, Features.ORB_MERGE, "whether orbs that fall together stay single, those who lie together for two seconds, and their experience", () -> {
			server.runOnServer(minecraft -> {
				for (int i = 0; i < ORBS; i++) {
					ExperienceOrb.award(minecraft.overworld(), Vec3.atBottomCenterOf(spot), 1);
				}
			});
			int first = server.computeOnServer(minecraft -> orbs(minecraft.overworld()).size());
			// Those that the game makes one by one only look for others later.
			server.runOnServer(minecraft -> {
				for (int i = 0; i < ORBS; i++) {
					minecraft.overworld().addFreshEntity(new ExperienceOrb(minecraft.overworld(), spot.getX() + 6.5, spot.getY(), spot.getZ() + 0.5, 1));
				}
			});
			waitForServer(context, server, FALLING_TICKS);
			return server.computeOnServer(minecraft -> {
				List<? extends ExperienceOrb> orbs = orbs(minecraft.overworld());
				int experience = orbs.stream().mapToInt(orb -> orb.getValue() * count(orb)).sum();
				LOGGER.info("There are {} orbs of {} at first, and {} of {} after two seconds", first, ORBS, orbs.size(), 2 * ORBS);
				orbs.forEach(ExperienceOrb::discard);
				return (first == ORBS) + " " + (orbs.size() == 2 * ORBS) + " " + experience;
			});
		}, "true true 400", "false false 400");
		server.runCommand("gamemode survival @a");
	}

	private static List<? extends ExperienceOrb> orbs(final ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(ExperienceOrb.class), orb -> true);
	}

	private static int count(final ExperienceOrb orb) {
		return (int) read(ExperienceOrb.class, "count", orb);
	}

	private static Object read(final Class<?> owner, final String name, final Object object) {
		try {
			Field field = owner.getDeclaredField(name);
			field.setAccessible(true);
			return field.get(object);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void checkSigns(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot.east(2)), 90.0F);
		compare(context, Features.SIGN_EDIT, "what a click on a sign does, on one that runs a command, and on one with wax", () -> clickSign(context, server, spot, "{}")
				+ ", " + clickSign(context, server, spot, "{allow_op_features:1b,front_text:{messages:[{text:\"a\",click_event:{action:\"run_command\",command:\"tag @s add "
				+ "clicked\"}},\"\",\"\",\"\"]}}") + ", " + clickSign(context, server, spot, "{is_waxed:1b}"), "nothing, runs, nothing", "opens, runs, nothing");
		CombatScenarios.holdItem(context, server, "minecraft:air");
		fill(server, spot, spot.east(), "minecraft:air");
	}

	/** Clicks the front of a new sign with a block in the hand, which must not end up next to the sign. */
	private static String clickSign(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot, final String data) {
		fill(server, spot, spot.east(), "minecraft:air");
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:oak_sign[rotation=12]%s", spot.getX(), spot.getY(), spot.getZ(), data));
		CombatScenarios.holdItem(context, server, "minecraft:stone");
		context.waitFor(client -> client.level.getBlockState(spot).is(Blocks.OAK_SIGN) && client.player.getMainHandItem().is(Items.STONE));
		context.waitTicks(SETTLE_TICKS);
		click(context, spot);
		waitForServer(context, server, SETTLE_TICKS);
		context.waitTicks(SETTLE_TICKS);
		boolean isOpen = context.computeOnClient(client -> client.gui.screen() instanceof AbstractSignEditScreen);
		context.setScreen(() -> null);
		boolean isRun = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).removeTag("clicked"));
		check(server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(spot.east()).isAir()), "a click on a sign should not place a block");
		waitForServer(context, server, SETTLE_TICKS);
		return isOpen ? "opens" : isRun ? "runs" : "nothing";
	}

	private static void checkChat(final ClientGameTestContext context, final TestServerContext server) {
		compare(context, Features.CHAT_LENGTH, "how much the chat takes", () -> {
			context.setScreen(() -> new ChatScreen("", false));
			context.waitTicks(2);
			String length = context.computeOnClient(client -> {
				EditBox input = (EditBox) read(ChatScreen.class, "input", client.gui.screen());
				input.setValue("x".repeat(1000));
				return String.valueOf(input.getValue().length());
			});
			context.setScreen(() -> null);
			return length;
		}, "100", "256");
		// A client without the mod sends what it can.
		compare(context, Features.CHAT_LENGTH, "what comes back of messages of 100 and 150 characters", () -> {
			context.runOnClient(client -> client.gui.hud.getChat().clearMessages(false));
			context.runOnClient(client -> client.player.connection.sendChat(LONG_TEXT.substring(0, 100)));
			context.runOnClient(client -> client.player.connection.sendChat(LONG_TEXT));
			waitForServer(context, server, SETTLE_TICKS);
			context.waitTicks(SETTLE_TICKS);
			return chat(context).stream().map(line -> {
				int length = (int) line.chars().filter(letter -> letter == 'x').count();
				return length > 50 ? String.valueOf(length) : line;
			}).collect(Collectors.joining(", "));
		}, "100, Messages can have at most 100 characters on this server", "100, 150");
	}

	/** What the chat shows, from the oldest line on. */
	private static List<String> chat(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			@SuppressWarnings("unchecked")
			List<GuiMessage> messages = (List<GuiMessage>) read(ChatComponent.class, "allMessages", client.gui.hud.getChat());
			return messages.reversed().stream().map(message -> message.content().getString()).toList();
		});
	}
}
