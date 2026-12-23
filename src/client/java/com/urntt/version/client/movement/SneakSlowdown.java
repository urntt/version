package com.urntt.version.client.movement;

import com.urntt.version.client.mixin.movement.PlayerFitInvoker;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Pose;

/** When sneaking slowed the input in the older versions. */
public final class SneakSlowdown {
	private SneakSlowdown() {
	}

	/**
	 * Whether 1.8.9 and 1.7.10 ({@code KeyboardInput}) would slow the input of this tick: exactly while the sneak key was
	 * held. A player who has no room to stand up, which could not happen there, stays slow after letting go of the key.
	 *
	 * @param slow whether the current game slows it
	 */
	public static boolean byKey(final LocalPlayer player, final boolean slow) {
		return player.input.keyPresses.shift() || slow && !((PlayerFitInvoker) player).version$fits(Pose.STANDING);
	}
}
