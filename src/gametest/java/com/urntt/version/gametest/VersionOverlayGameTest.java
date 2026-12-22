package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Measures the parts of the HUD that show the player's state, the chat, and who is on the server in a singleplayer world,
 * each in both of its versions, through what the HUD draws.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionOverlayGameTest implements FabricClientGameTest {
	private static final float DAMAGE = 4.0F;
	private static final String FOOD = "hud/food_";
	/** The players a singleplayer world has room for. */
	private static final int SLOTS = 8;
	private static final int LIST_WIDTH = 150;
	/** In the order they come, which is not the order of their names. */
	private static final List<String> OTHERS = List.of("Zoe", "Adam");

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("gamerule natural_health_regeneration false");
			context.waitTicks(5);

			checkHeartFlash(context, server);
			checkBoatFood(context, server);
			checkCrosshair(context);
			checkChatPosition(context);
			checkPlayerList(context, server);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkHeartFlash(final ClientGameTestContext context, final TestServerContext server) {
		String currentHurt = OverlayScenarios.heartFlashes(context, server, VersionOverlayGameTest::hurt);
		String currentHealed = OverlayScenarios.heartFlashes(context, server, VersionOverlayGameTest::heal);
		setVersion(context, Features.HEART_FLASH, GameVersion.V1_7_10);
		String oldHurt = OverlayScenarios.heartFlashes(context, server, VersionOverlayGameTest::hurt);
		String oldHealed = OverlayScenarios.heartFlashes(context, server, VersionOverlayGameTest::heal);
		setVersion(context, Features.HEART_FLASH, GameVersion.CURRENT);
		LOGGER.info("How the hearts flash after damage and after healing, current: \"{}\" and \"{}\"; 1.7.10: \"{}\" and \"{}\"",
				currentHurt, currentHealed, oldHurt, oldHealed);
		check(currentHurt.replace('L', '#').equals("###...###...###") && currentHurt.startsWith("L"), "the current hearts should "
				+ "flash three times after damage, with the lost ones, but did " + currentHurt);
		check(currentHealed.replace('L', '#').equals("##...###"), "the current hearts should flash twice after healing, but did "
				+ currentHealed);
		check(oldHurt.equals("###...##"), "1.7.10's hearts should flash twice after damage, without the lost ones, but did "
				+ oldHurt);
		check(oldHealed.isEmpty(), "1.7.10's hearts should not flash after healing, but did " + oldHealed);
	}

	private static void hurt(final ServerPlayer player) {
		player.hurtServer(player.level(), player.damageSources().generic(), DAMAGE);
	}

	/**
	 * Heals within the player's own tick, as food and effects do. The hearts only flash then: health changed at another time
	 * reaches the client with the entity's data first, which does not count as healing there.
	 */
	private static void heal(final ServerPlayer player) {
		player.addEffect(new MobEffectInstance(MobEffects.INSTANT_HEALTH, 1));
	}

	private static void checkBoatFood(final ClientGameTestContext context, final TestServerContext server) {
		int current = OverlayScenarios.inBoat(context, server, () -> HudScenarios.drawnStartingWith(context, FOOD).size());
		setVersion(context, Features.BOAT_FOOD, GameVersion.V1_8_9);
		int old = OverlayScenarios.inBoat(context, server, () -> HudScenarios.drawnStartingWith(context, FOOD).size());
		int oldOnFoot = HudScenarios.drawnStartingWith(context, FOOD).size();
		setVersion(context, Features.BOAT_FOOD, GameVersion.CURRENT);
		LOGGER.info("Parts of the hunger bar drawn in a boat, current and 1.8.9, and on foot with 1.8.9: {}, {} and {}", current,
				old, oldOnFoot);
		check(current > 0, "the current HUD should show the hunger bar in a boat");
		check(old == 0, "1.8.9's HUD should not show the hunger bar in a boat, but drew " + old + " parts of it");
		check(oldOnFoot == current, "1.8.9's HUD should show the hunger bar on foot, but drew " + oldOnFoot + " parts of it");
	}

	private static void checkCrosshair(final ClientGameTestContext context) {
		List<Integer> current = new ArrayList<>();
		List<Integer> old = new ArrayList<>();
		for (CameraType view : CameraType.values()) {
			current.add(OverlayScenarios.crosshair(context, view).size());
			setVersion(context, Features.CROSSHAIR_F5, GameVersion.V1_8_9);
			old.add(OverlayScenarios.crosshair(context, view).size());
			setVersion(context, Features.CROSSHAIR_F5, GameVersion.CURRENT);
		}
		LOGGER.info("Crosshairs drawn in first person and in third person from behind and in front, current and 1.8.9: {} and {}",
				current, old);
		check(current.equals(List.of(1, 0, 0)), "the current crosshair should only be drawn in first person, but " + current);
		check(old.equals(List.of(1, 1, 1)), "1.8.9's crosshair should be drawn in every view, but " + old);
	}

	private static void checkChatPosition(final ClientGameTestContext context) {
		int current = OverlayScenarios.chatMargin(context);
		setVersion(context, Features.CHAT_POSITION, GameVersion.V1_8_9);
		int old = OverlayScenarios.chatMargin(context);
		setVersion(context, Features.CHAT_POSITION, GameVersion.CURRENT);
		LOGGER.info("Pixels between the chat and the bottom of the screen, current and 1.8.9: {} and {}", current, old);
		check(current == 40, "the current chat should end 40 pixels above the bottom of the screen, but ended " + current);
		check(old == 28, "1.8.9's chat should end 28 pixels above the bottom of the screen, but ended " + old);
	}

	private static void checkPlayerList(final ClientGameTestContext context, final TestServerContext server) {
		String own = context.computeOnClient(client -> client.player.getGameProfile().name());
		OverlayScenarios.joinOthers(context, server, OTHERS);
		OverlayScenarios.showPlayerList(context);
		List<TextRecorder.Text> currentNames = names(own);
		LOGGER.info("The names in the current player list: {}, with \"{}\" and \"{}\"", currentNames, TextRecorder.drawn("Header"),
				TextRecorder.drawn("Footer"));
		check(currentNames.size() == 3 && currentNames.get(2).y() < currentNames.get(1).y(), "the current list should sort the "
				+ "names, but " + currentNames);
		check(TextRecorder.drawn("Header").size() == 1 && TextRecorder.drawn("Footer").size() == 1,
				"the current list should have a header and a footer");

		setVersion(context, Features.TAB_LIST, GameVersion.V1_7_10);
		OverlayScenarios.showPlayerList(context);
		setVersion(context, Features.TAB_LIST, GameVersion.CURRENT);
		int left = (OverlayScenarios.guiWidth(context) - LIST_WIDTH) / 2;
		List<TextRecorder.Text> names = names(own);
		List<FillRecorder.Fill> background = FillRecorder.at(left - 1, 9);
		List<FillRecorder.Fill> slots = FillRecorder.from(left);
		List<SpriteRecorder.Sprite> pings = SpriteRecorder.drawnStartingWith("icon/ping_");
		List<TextRecorder.Text> scores = new ArrayList<>(TextRecorder.drawn("7"));
		scores.addAll(TextRecorder.drawn("0"));
		LOGGER.info("1.7.10's player list on a screen {} wide: names {}, scores {}, background {}, slots {}, pings {}",
				OverlayScenarios.guiWidth(context), names, scores, background, slots, pings);
		check(names.equals(List.of(new TextRecorder.Text(own, left, 10), new TextRecorder.Text(OTHERS.get(0), left, 19),
				new TextRecorder.Text(OTHERS.get(1), left, 28))), "1.7.10's list should have the names in the order the players "
				+ "came, but " + names);
		check(TextRecorder.drawn("Header").isEmpty() && TextRecorder.drawn("Footer").isEmpty(),
				"1.7.10's list should have no header and no footer");
		check(background.size() == 1 && background.getFirst().x1() == left + LIST_WIDTH
				&& background.getFirst().y1() == 10 + SLOTS * 9, "1.7.10's list should have a background for all " + SLOTS
				+ " slots, but " + background);
		check(slots.size() == SLOTS, "1.7.10's list should have " + SLOTS + " slots, but " + slots);
		for (int slot = 0; slot < SLOTS; slot++) {
			FillRecorder.Fill fill = slots.get(slot);
			check(fill.y0() == 10 + slot * 9 && fill.x1() == left + LIST_WIDTH - 1 && fill.y1() == fill.y0() + 8,
					"slot " + slot + " should be 149 by 8, 9 below the one before, but " + fill);
		}
		check(pings.size() == 3 && pings.stream().allMatch(ping -> ping.x() == left + LIST_WIDTH - 12 && ping.width() == 10),
				"1.7.10's list should have the pings 12 before the end of the slots, but " + pings);
		int scoreEnd = left + LIST_WIDTH - 17;
		int digit = context.computeOnClient(client -> client.font.width("7"));
		check(scores.equals(List.of(new TextRecorder.Text("7", scoreEnd - digit, 19), new TextRecorder.Text("0", scoreEnd - digit, 10),
				new TextRecorder.Text("0", scoreEnd - digit, 28))), "1.7.10's list should show a score for every player, but "
				+ scores);
		OverlayScenarios.leaveOthers(context, server, OTHERS);
	}

	/** Where the names of the player and of the others were drawn, in the order they came. */
	private static List<TextRecorder.Text> names(final String own) {
		List<TextRecorder.Text> names = new ArrayList<>(TextRecorder.drawn(own));
		OTHERS.forEach(name -> names.addAll(TextRecorder.drawn(name)));
		return names;
	}
}
