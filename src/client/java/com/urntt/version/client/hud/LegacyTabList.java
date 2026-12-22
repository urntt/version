package com.urntt.version.client.hud;

import com.urntt.version.feature.Features;
import java.util.Iterator;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.numbers.NumberFormat;
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import org.jspecify.annotations.Nullable;

/** Minecraft 1.7.10's player list, for {@link Features#TAB_LIST}. See {@code docs/behavior.md}. */
public final class LegacyTabList {
	private static final int TOP = 10;
	private static final int ROW_HEIGHT = 9;
	private static final int MAX_ROWS = 20;
	private static final int MAX_WIDTH = 300;
	private static final int MAX_COLUMN_WIDTH = 150;
	/** The most players 1.7.10's join packet had room for ({@code LoginS2CPacket}). */
	private static final int MAX_SLOTS = 255;
	private static final int BACKGROUND = 0x80000000;
	private static final int SLOT = 0x20FFFFFF;
	private static final int WHITE = 0xFFFFFFFF;
	/** What the ping icon takes up at the end of a slot. */
	private static final int PING_WIDTH = 12;
	private static final int SCORE_MARGIN = 5;

	private LegacyTabList() {
	}

	/** The connection's knowledge of how many players fit on the server, which the server sends when the player joins. */
	public interface MaxPlayers {
		int version$getMaxPlayers();
	}

	/** Draws a player's ping icon as the game does, at the end of a slot that starts at {@code x}. */
	@FunctionalInterface
	public interface PingIcon {
		void draw(GuiGraphicsExtractor graphics, int slotWidth, int x, int y, PlayerInfo info);
	}

	/**
	 * Draws the list as 1.7.10 did ({@code GameGui.render}): a slot for each player the server has room for, in as many
	 * columns as it takes to have at most 20 rows, filled row by row in the order the players came, without heads, a
	 * header, or a footer. An objective's scores are numbers, where the name leaves enough room.
	 */
	public static void extract(final GuiGraphicsExtractor graphics, final int screenWidth, final Scoreboard scoreboard,
			final @Nullable Objective objective, final Function<PlayerInfo, Component> names, final PingIcon pingIcon) {
		Minecraft minecraft = Minecraft.getInstance();
		Font font = minecraft.font;
		ClientPacketListener connection = minecraft.player.connection;
		int slots = Math.clamp(((MaxPlayers) connection).version$getMaxPlayers(), 0, MAX_SLOTS);
		int columns = 1;
		int rows = slots;
		while (rows > MAX_ROWS) {
			columns++;
			rows = (slots + columns - 1) / columns;
		}
		int width = Math.min(MAX_WIDTH / columns, MAX_COLUMN_WIDTH);
		int left = (screenWidth - columns * width) / 2;
		graphics.fill(left - 1, TOP - 1, left + width * columns, TOP + ROW_HEIGHT * rows, BACKGROUND);
		Iterator<PlayerInfo> players = connection.getListedOnlinePlayers().iterator();
		for (int slot = 0; slot < slots; slot++) {
			int x = left + slot % columns * width;
			int y = TOP + slot / columns * ROW_HEIGHT;
			graphics.fill(x, y, x + width - 1, y + ROW_HEIGHT - 1, SLOT);
			if (players.hasNext()) {
				PlayerInfo player = players.next();
				Component name = names.apply(player);
				graphics.text(font, name, x, y, WHITE);
				if (objective != null) {
					Component score = score(scoreboard, objective, player);
					int scoreLeft = x + font.width(name) + SCORE_MARGIN;
					int scoreRight = x + width - PING_WIDTH - SCORE_MARGIN;
					if (scoreRight - scoreLeft > SCORE_MARGIN) {
						graphics.text(font, score, scoreRight - font.width(score), y, WHITE);
					}
				}
				// The game draws the icon 11 pixels before the end of a slot, 1.7.10 drew it 12 before.
				pingIcon.draw(graphics, width - 1, x, y, player);
			}
		}
	}

	/** 1.7.10 showed 0 for a player without a score ({@code Scoreboard.getScore}). */
	private static Component score(final Scoreboard scoreboard, final Objective objective, final PlayerInfo player) {
		ReadOnlyScoreInfo score = scoreboard.getPlayerScoreInfo(ScoreHolder.fromGameProfile(player.getProfile()), objective);
		NumberFormat format = objective.numberFormatOrDefault(StyledFormat.PLAYER_LIST_DEFAULT);
		return score == null ? format.format(0) : score.formatValue(format);
	}
}
