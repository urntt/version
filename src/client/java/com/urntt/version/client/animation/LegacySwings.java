package com.urntt.version.client.animation;

import java.util.function.BooleanSupplier;
import net.minecraft.client.player.LocalPlayer;

/**
 * Swings of the player's own arm that are drawn differently from what the game does, without changing what the client
 * tells the server: those that 1.8.9 did not have ({@code Features.USE_SWING} and {@code Features.DROP_SWING}). Only
 * used on the client's own thread.
 *
 * <p>{@code LivingEntity.swing} still runs for them, only without starting the swing, because other mods hang on to it:
 * ViaFabricPlus tells older servers of a swing there.
 */
public final class LegacySwings {
	/**
	 * How long after a use the server's swing for it is expected, in ticks. A server that decides about a use on its own
	 * sends the player the swing, without saying what it is for.
	 */
	private static final int SERVER_SWING_TICKS = 20;

	private static boolean hidden;
	private static int serverSwingHiddenUntil;

	private LegacySwings() {
	}

	/** Runs {@code swing}, which calls {@code LivingEntity.swing}, without drawing the swing. */
	public static boolean withoutDrawing(final BooleanSupplier swing) {
		boolean before = hidden;
		hidden = true;
		try {
			return swing.getAsBoolean();
		} finally {
			hidden = before;
		}
	}

	/** Whether the swing that starts right now is one of {@link #withoutDrawing}. */
	public static boolean isHidden() {
		return hidden;
	}

	/** Notes that {@code player} used an item or an entity, whose swing the server may send. */
	public static void hideServerSwing(final LocalPlayer player) {
		serverSwingHiddenUntil = player.tickCount + SERVER_SWING_TICKS;
	}

	/** Notes that {@code player} clicked a block, whose swing the server may send too, and which is drawn. */
	public static void showServerSwing(final LocalPlayer player) {
		serverSwingHiddenUntil = player.tickCount;
	}

	/** Whether a swing the server sends {@code player} now is most likely for a use that does not swing. */
	public static boolean hidesServerSwing(final LocalPlayer player) {
		// The tick count starts over with every new player, after a death or in another world.
		int left = serverSwingHiddenUntil - player.tickCount;
		return left > 0 && left <= SERVER_SWING_TICKS;
	}
}
