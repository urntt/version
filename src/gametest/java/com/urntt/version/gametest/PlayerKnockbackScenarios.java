package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Hits on a real player: the test's player stands at {@code base} and takes hits from another player on the server, two
 * blocks west and facing east. What counts is the speed the server sends the player and the speed it keeps.
 */
@SuppressWarnings("UnstableApiUsage")
public final class PlayerKnockbackScenarios {
	private static final float EAST = -90.0F;
	/** Ticks between two hits of a combo, the damage cooldown. */
	private static final int COMBO_TICKS = 10;
	private static final int LANDING_TICKS = 30;
	private static final int SEND_TICKS = 3;
	/** Any weapon is fully charged at once with this attack speed. */
	private static final double INSTANT_ATTACK_SPEED = 1024.0;

	private static final List<Vec3> SENT = new ArrayList<>();

	private PlayerKnockbackScenarios() {
	}

	/** Called by the test-only mixin on the client thread, for each speed the server sends the player. */
	public static void record(final Vec3 speed) {
		SENT.add(speed);
	}

	/** Whether the attacker's connection is older than the target's, which decided the timing in 1.7.10. */
	enum Joined { BEFORE_TARGET, AFTER_TARGET }

	/**
	 * Two sprinting hits, the second at the end of the first one's damage cooldown, while the player is in the air.
	 *
	 * @return for both hits, the player's speed on the server right before it and the speed the client received, and how
	 *         far the player was from the start in the end
	 */
	static Combo combo(final ClientGameTestContext context, final TestServerContext server, final BlockPos base, final Joined joined) {
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		context.waitTicks(LANDING_TICKS);
		context.runOnClient(client -> SENT.clear());
		Vec3 beforeFirst = hit(server, joined);
		context.waitTicks(COMBO_TICKS);
		Vec3 beforeSecond = hit(server, joined);
		context.waitTicks(SEND_TICKS);
		List<Vec3> sent = context.computeOnClient(client -> List.copyOf(SENT));
		context.waitTicks(LANDING_TICKS);
		double distance = context.computeOnClient(client -> client.player.getX()) - (base.getX() + 0.5);
		TestSupport.check(sent.size() == 2, "each of the two hits should send the player one speed, but the client got " + sent);
		return new Combo(beforeFirst, sent.get(0), beforeSecond, sent.get(1), distance);
	}

	/** @return the player's speed on the server right before the hit */
	private static Vec3 hit(final TestServerContext server, final Joined joined) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer target = player(minecraft.getPlayerList().getPlayers());
			FakePlayer attacker = FakePlayer.get(target.level());
			attacker.snapTo(target.getX() - 2.0, target.getY(), target.getZ(), EAST, 0.0F);
			attacker.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WOODEN_SWORD));
			attacker.getAttribute(Attributes.ATTACK_SPEED).setBaseValue(INSTANT_ATTACK_SPEED);
			attacker.setSprinting(true);
			target.setHealth(target.getMaxHealth());
			target.damageCooldownTime = 0;
			Vec3 before = target.getDeltaMovement();
			Connection connection = new AttackerConnection(attacker);
			List<Connection> connections = minecraft.getConnection().getConnections();
			connections.add(joined == Joined.BEFORE_TARGET ? 0 : connections.size(), connection);
			try {
				attacker.attack(target);
			} finally {
				connections.remove(connection);
			}
			return before;
		});
	}

	private static ServerPlayer player(final List<ServerPlayer> players) {
		return players.getFirst();
	}

	/** Stands for the attacker's connection in the server's list, whose order is the order of joining. */
	private static final class AttackerConnection extends Connection {
		private final ServerPlayer attacker;

		private AttackerConnection(final ServerPlayer attacker) {
			super(PacketFlow.SERVERBOUND);
			this.attacker = attacker;
		}

		@Override
		public PacketListener getPacketListener() {
			return this.attacker.connection;
		}
	}

	record Combo(Vec3 beforeFirst, Vec3 first, Vec3 beforeSecond, Vec3 second, double distance) {
	}
}
