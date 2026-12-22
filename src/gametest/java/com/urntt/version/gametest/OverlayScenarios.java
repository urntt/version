package com.urntt.version.gametest;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.client.CameraType;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoRemovePacket;
import net.minecraft.network.protocol.game.ClientboundPlayerInfoUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.server.level.ServerPlayer;

/** Scenarios for the parts of the HUD that show the player's state, the chat, and who is on the server. */
@SuppressWarnings("UnstableApiUsage")
final class OverlayScenarios {
	/** Ticks to draw a few frames with the current settings. */
	private static final int DRAW_TICKS = 3;
	/** Longer than any version's hearts flash. */
	private static final int FLASH_TICKS = 30;
	private static final String BOAT = "version_overlay_boat";
	/** Where the chat's lines start before the GUI moves them to the screen's edge. */
	private static final int CHAT_LEFT = -4;
	private static final String OBJECTIVE = "version_overlay";

	private OverlayScenarios() {
	}

	/**
	 * How the hearts flash after {@code change}: a character for each tick from the first flash to the last, {@code .} for
	 * none, {@code #} for a flash, and {@code L} for one that also shows the hearts the player had before.
	 */
	static String heartFlashes(final ClientGameTestContext context, final TestServerContext server,
			final Consumer<ServerPlayer> change) {
		server.runOnServer(minecraft -> change.accept(CombatScenarios.player(minecraft)));
		StringBuilder flashes = new StringBuilder();
		for (int tick = 0; tick < FLASH_TICKS; tick++) {
			SpriteRecorder.clear();
			context.waitTick();
			boolean lost = !SpriteRecorder.drawn("hud/heart/full_blinking").isEmpty()
					|| !SpriteRecorder.drawn("hud/heart/half_blinking").isEmpty();
			boolean flash = !SpriteRecorder.drawn("hud/heart/container_blinking").isEmpty();
			flashes.append(lost ? 'L' : flash ? '#' : '.');
		}
		return flashes.toString().replaceAll("^\\.+|\\.+$", "");
	}

	/** Puts the player into a boat for {@code measure}. */
	static <T> T inBoat(final ClientGameTestContext context, final TestServerContext server,
			final Supplier<T> measure) {
		server.runCommand("execute at @p run summon minecraft:oak_boat ~ ~ ~ {Tags:[\"" + BOAT + "\"]}");
		server.runCommand("ride @p mount @e[tag=" + BOAT + ",limit=1]");
		context.waitFor(client -> client.player.isPassenger());
		try {
			return measure.get();
		} finally {
			server.runCommand("ride @p dismount");
			server.runCommand("kill @e[tag=" + BOAT + "]");
			context.waitFor(client -> !client.player.isPassenger());
		}
	}

	/** The crosshairs drawn in {@code view}. */
	static List<SpriteRecorder.Sprite> crosshair(final ClientGameTestContext context, final CameraType view) {
		context.runOnClient(client -> client.options.setCameraType(view));
		context.waitTick();
		List<SpriteRecorder.Sprite> drawn = HudScenarios.drawn(context, "hud/crosshair");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		return drawn;
	}

	/** How far above the bottom of the screen the chat ends, in the GUI's scaled pixels. */
	static int chatMargin(final ClientGameTestContext context) {
		context.runOnClient(client -> client.gui.hud.getChat().addClientSystemMessage(Component.literal("Chat")));
		FillRecorder.clear();
		context.waitTicks(DRAW_TICKS);
		int height = context.computeOnClient(client -> client.getWindow().getGuiScaledHeight());
		return height - FillRecorder.from(CHAT_LEFT).stream().mapToInt(FillRecorder.Fill::y1).max()
				.orElseThrow(() -> new AssertionError("the chat should be drawn"));
	}

	/** The GUI's width in its scaled pixels. */
	static int guiWidth(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.getWindow().getGuiScaledWidth());
	}

	/** Draws the player list for a few frames, for the recorders. */
	static void showPlayerList(final ClientGameTestContext context) {
		SpriteRecorder.clear();
		FillRecorder.clear();
		TextRecorder.clear();
		context.getInput().holdKey(options -> options.keyPlayerList);
		context.waitTicks(DRAW_TICKS);
		context.getInput().releaseKey(options -> options.keyPlayerList);
		context.waitTick();
	}

	/**
	 * Tells the client that players with {@code names} came, one after another, that the first has a score of 7 in the
	 * list, and a header and a footer.
	 */
	static void joinOthers(final ClientGameTestContext context, final TestServerContext server, final List<String> names) {
		server.runCommand("scoreboard objectives add " + OBJECTIVE + " dummy");
		server.runCommand("scoreboard objectives setdisplay list " + OBJECTIVE);
		server.runCommand("scoreboard players set " + names.getFirst() + " " + OBJECTIVE + " 7");
		server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			for (String name : names) {
				ServerPlayer other = FakePlayer.get(player.level(), new GameProfile(id(name), name));
				player.connection.send(ClientboundPlayerInfoUpdatePacket.createPlayerInitializing(List.of(other)));
			}
			player.connection.send(new ClientboundTabListPacket(Component.literal("Header"), Component.literal("Footer")));
		});
		context.waitFor(client -> client.getConnection().getListedOnlinePlayers().size() == names.size() + 1);
	}

	static void leaveOthers(final ClientGameTestContext context, final TestServerContext server, final List<String> names) {
		server.runCommand("scoreboard objectives remove " + OBJECTIVE);
		server.runOnServer(minecraft -> CombatScenarios.player(minecraft).connection
				.send(new ClientboundPlayerInfoRemovePacket(names.stream().map(OverlayScenarios::id).toList())));
		context.waitFor(client -> client.getConnection().getListedOnlinePlayers().size() == 1);
	}

	private static UUID id(final String name) {
		return UUIDUtil.createOfflinePlayerUUID(name);
	}
}
