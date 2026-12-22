package com.urntt.version.combat;

import com.urntt.version.feature.Features;
import com.urntt.version.mixin.combat.EntityCollideInvoker;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A player's hit on another player with 1.7.10's {@link Features#KNOCKBACK}.
 *
 * <p>The server keeps a speed for every player: each tick, it moves the player by that speed without input, applies
 * gravity and friction, and puts the player back. A hit changes this speed, and the server sends it to the player,
 * whose client moves by it. Since 1.8, a player's hit is sent at once and then taken back on the server. 1.7.10 sent it
 * at the end of the server's tick, like the hits of mobs, and kept it, so the next hit added to what was left of it.
 */
public final class LegacyMotion {
	private static final double GRAVITY = 0.08;
	private static final double VERTICAL_DRAG = 0.98F;
	private static final double AIR_FRICTION = 0.91F;
	private static final double WATER_DRAG = 0.8F;
	private static final double LAVA_DRAG = 0.5;
	private static final double FLUID_SINKING = 0.02;

	/** What the mod keeps for each player on the server. */
	public interface Holder {
		/** The speed to send with the next motion packet, or {@code null} for the player's speed at that time. */
		@Nullable Vec3 version$speedToSend();

		void version$setSpeedToSend(@Nullable Vec3 speed);
	}

	private LegacyMotion() {
	}

	/**
	 * Decides which speed the end of the server's tick sends for a hit.
	 *
	 * <p>1.7.10 handled the packets of one connection after the other, in the order in which they had joined, and sent
	 * the speed afterwards. So if the attacker had joined before the target, the target's own packet of the same tick
	 * had already moved the speed on by a tick. The current server handles packets as they arrive, so the order is taken
	 * from the connections instead of leaving it to chance.
	 */
	public static void hit(final Player attacker, final ServerPlayer target) {
		Vec3 speed = target.getDeltaMovement();
		((Holder) target).version$setSpeedToSend(joinedBefore(attacker, target) ? moveOn(target, speed) : speed);
	}

	private static boolean joinedBefore(final Player attacker, final ServerPlayer target) {
		if (!(attacker instanceof ServerPlayer player)) {
			return false;
		}
		List<Connection> connections = target.level().getServer().getConnection().getConnections();
		synchronized (connections) {
			for (Connection connection : connections) {
				if (connection.getPacketListener() == player.connection) {
					return true;
				}
				if (connection.getPacketListener() == target.connection) {
					return false;
				}
			}
		}
		return false;
	}

	/** A player's speed after one tick of 1.7.10's movement without input, from where the player is. */
	private static Vec3 moveOn(final ServerPlayer player, final Vec3 speed) {
		Vec3 moved = ((EntityCollideInvoker) player).version$collide(speed);
		double x = moved.x == speed.x ? speed.x : 0.0;
		double y = moved.y == speed.y ? speed.y : 0.0;
		double z = moved.z == speed.z ? speed.z : 0.0;
		if (player.isInWater() || player.isInLava()) {
			double drag = player.isInWater() ? WATER_DRAG : LAVA_DRAG;
			return new Vec3(x * drag, y * drag - FLUID_SINKING, z * drag);
		}
		double friction = AIR_FRICTION * (player.onGround() ? groundFriction(player) : 1.0);
		return new Vec3(x * friction, (y - GRAVITY) * VERTICAL_DRAG, z * friction);
	}

	/** The friction of the block below the player's center. */
	private static double groundFriction(final ServerPlayer player) {
		BlockPos below = BlockPos.containing(player.getX(), Math.floor(player.getBoundingBox().minY) - 1.0, player.getZ());
		return player.level().getBlockState(below).getBlock().getFriction();
	}
}
