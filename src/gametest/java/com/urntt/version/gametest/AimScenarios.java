package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What the client aims at and hits, and where it shows mobs. The player stands at a spot on flat ground, facing east or
 * west, in survival mode.
 */
@SuppressWarnings("UnstableApiUsage")
final class AimScenarios {
	/** How many ticks a course waits for mining to start after a miss: longer than the current delay of 10. */
	static final int WATCHED_TICKS = 20;
	private static final String STAND = "version_aim_stand";
	private static final String MOB = "version_aim_mob";
	private static final float EAST = -90.0F;
	private static final float WEST = 90.0F;
	/** At most this many ticks for a mob to appear or settle. */
	private static final int TIMEOUT_TICKS = 100;
	/** Long enough for a pushed mob to come to rest again. */
	private static final int SETTLE_TICKS = 20;
	private static final double REACH_OF_COURSE = 8.0;

	private AimScenarios() {
	}

	/**
	 * Obsidian two blocks east of the player at eye height. The player holds attack while looking west into the air, and
	 * turns to the obsidian a tick later without letting go.
	 *
	 * @return the ticks from the turn until mining starts, or {@link #WATCHED_TICKS} if it does not start before
	 */
	static int ticksToMineAfterMiss(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		BlockPos block = spot.offset(2, 1, 0);
		fill(server, block, block, "minecraft:obsidian");
		teleport(context, server, Vec3.atBottomCenterOf(spot), WEST);
		context.waitTicks(2);
		context.getInput().holdKey(options -> options.keyAttack);
		try {
			context.waitTick();
			context.runOnClient(client -> {
				client.player.setYRot(EAST);
				client.player.yRotO = EAST;
			});
			int ticks = 0;
			while (ticks < WATCHED_TICKS && !context.computeOnClient(client -> client.gameMode.isDestroying())) {
				context.waitTick();
				ticks++;
			}
			return ticks;
		} finally {
			context.getInput().releaseKey(options -> options.keyAttack);
			context.waitFor(client -> !client.gameMode.isDestroying());
			fill(server, block, block, "minecraft:air");
		}
	}

	/**
	 * Stone whose near side is 3.5 blocks east of the player, and an armor stand {@code distance} blocks east, measured to
	 * its center (its box is 0.5 blocks wide).
	 *
	 * @return what the client picks
	 */
	static HitResult.Type pickPastStand(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final double distance) {
		BlockPos block = spot.offset(4, 1, 0);
		fill(server, block, block, "minecraft:stone");
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:armor_stand %.3f %d %.3f {NoGravity:1b,Invulnerable:1b,Tags:[\"%s\"]}",
				spot.getX() + 0.5 + distance, spot.getY(), spot.getZ() + 0.5, STAND));
		AABB course = new AABB(spot).inflate(REACH_OF_COURSE);
		try {
			context.waitFor(client -> !client.level.getEntitiesOfClass(ArmorStand.class, course).isEmpty()
					&& !client.level.getBlockState(block).isAir());
			return context.computeOnClient(client -> client.player.raycastHitResult(1.0F, client.player).getType());
		} finally {
			discard(context, server, STAND, course);
			fill(server, block, block, "minecraft:air");
		}
	}

	/**
	 * A husk that cannot walk, four blocks east of the player. The client is told that it moves by {@code speed}, as
	 * after a hit, while it stays where it is on the server. Then the server moves it by half a block. Last, the client is
	 * told a position and a speed at once.
	 */
	static MobMotion moveMob(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final Vec3 speed, final int ticks) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:husk %d.5 %d %d.5 {Silent:1b,PersistenceRequired:1b,"
						+ "Tags:[\"%s\"],attributes:[{id:\"minecraft:movement_speed\",base:0.0}]}",
				spot.getX() + 4, spot.getY(), spot.getZ(), MOB));
		AABB course = new AABB(spot).inflate(REACH_OF_COURSE);
		try {
			context.waitFor(client -> clientHusk(client, course) != null, TIMEOUT_TICKS);
			// Looking around would make the server send its position too, which corrects the client's.
			server.runOnServer(minecraft -> CombatScenarios.husk(minecraft, MOB).removeFreeWill());
			context.waitTicks(10);
			Vec3 start = context.computeOnClient(client -> clientHusk(client, course).position());
			context.runOnClient(client -> clientHusk(client, course).lerpMotion(speed));
			List<Vec3> moved = new ArrayList<>();
			for (int tick = 0; tick < ticks; tick++) {
				context.waitTick();
				moved.add(context.computeOnClient(client -> clientHusk(client, course).position()).subtract(start));
			}
			// Let it come to rest, because it also moves on by itself while it follows the server.
			context.waitTicks(SETTLE_TICKS);
			server.runOnServer(minecraft -> {
				Husk husk = CombatScenarios.husk(minecraft, MOB);
				husk.setPos(husk.getX() + 0.5, husk.getY(), husk.getZ());
			});
			context.waitTicks(20);
			Vec3 onServer = server.computeOnServer(minecraft -> CombatScenarios.husk(minecraft, MOB).position());
			Vec3 onClient = context.computeOnClient(client -> clientHusk(client, course).position());
			Vec3 told = onClient.add(0.5, 0.0, 0.0);
			context.runOnClient(client -> {
				Husk husk = clientHusk(client, course);
				husk.getInterpolation().interpolateTo(PositionPath.of(told), husk.getYRot(), husk.getXRot(), true);
				husk.lerpMotion(speed);
			});
			context.waitTicks(2);
			Vec3 followed = context.computeOnClient(client -> clientHusk(client, course).getInterpolation().target().position());
			return new MobMotion(moved, onClient.distanceTo(onServer), followed.subtract(told));
		} finally {
			discard(context, server, MOB, course);
		}
	}

	/**
	 * How far the client had moved the mob after each tick, and how far it was from the server's position a second after
	 * the server had moved it, and how much its own movement had shifted the position it was following from the one it was told.
	 */
	record MobMotion(List<Vec3> moved, double offAfterUpdate, Vec3 targetShift) {
	}

	private static Husk clientHusk(final Minecraft client, final AABB course) {
		List<Husk> husks = client.level.getEntitiesOfClass(Husk.class, course);
		return husks.isEmpty() ? null : husks.getFirst();
	}

	private static void discard(final ClientGameTestContext context, final TestServerContext server, final String tag,
			final AABB course) {
		server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			player.level().getEntitiesOfClass(Entity.class, course, entity -> entity.entityTags().contains(tag))
					.forEach(Entity::discard);
		});
		context.waitTicks(2);
	}
}
