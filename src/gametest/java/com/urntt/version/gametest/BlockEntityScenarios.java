package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BeaconBeamOwner;
import net.minecraft.world.level.block.entity.TheEndPortalBlockEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Courses for the block entity features: a spawner, a beacon, and an end portal in front of the player, and what is drawn
 * of them.
 */
@SuppressWarnings("UnstableApiUsage")
final class BlockEntityScenarios {
	private static final float EAST = -90.0F;
	/** Ticks to draw a few frames with the current settings. */
	private static final int DRAW_TICKS = 3;

	private BlockEntityScenarios() {
	}

	/** A zombie spawner at eye level three blocks east of {@code base}, with the player at {@code base} facing it. */
	static BlockPos spawner(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spawner = base.offset(3, 1, 0);
		server.runCommand(String.format(Locale.ROOT,
				"setblock %d %d %d minecraft:spawner{SpawnData:{entity:{id:\"minecraft:zombie\"}}}", spawner.getX(),
				spawner.getY(), spawner.getZ()));
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		context.waitFor(client -> !client.level.getBlockState(spawner).isAir());
		return spawner;
	}

	/** The spawner mobs drawn in the next few frames. */
	static List<BlockEntityPoses.Mob> mobs(final ClientGameTestContext context) {
		BlockEntityPoses.clear();
		context.waitTicks(DRAW_TICKS);
		return BlockEntityPoses.mobs();
	}

	/**
	 * A beacon on a pyramid of iron blocks {@code distance} blocks east of {@code base}, with the player at {@code base}
	 * facing it, once its beam is up.
	 */
	static BlockPos beacon(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int distance) {
		BlockPos beacon = base.offset(distance, 1, 0);
		fill(server, beacon.offset(-1, -1, -1), beacon.offset(1, -1, 1), "minecraft:iron_block");
		fill(server, beacon, beacon, "minecraft:beacon");
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		context.waitFor(client -> client.level.getBlockEntity(beacon) instanceof BeaconBeamOwner owner
				&& !owner.getBeamSections().isEmpty());
		return beacon;
	}

	/** Moves the player to {@code distance} blocks west of {@code beacon}, facing it, and waits for the chunks there. */
	static void watchBeaconFrom(final ClientGameTestContext context, final TestServerContext server, final BlockPos beacon,
			final int distance) {
		teleport(context, server, Vec3.atBottomCenterOf(beacon.offset(-distance, -1, 0)), EAST);
		// A beacon whose chunk was loaded again draws its beam once it has checked the blocks above it again.
		context.waitFor(client -> client.level.getBlockEntity(beacon) instanceof BeaconBeamOwner owner
				&& !owner.getBeamSections().isEmpty());
		context.waitTicks(DRAW_TICKS);
	}

	/** The beam sections drawn in the next few frames. */
	static List<BlockEntityPoses.Beam> beams(final ClientGameTestContext context) {
		BlockEntityPoses.clear();
		context.waitTicks(DRAW_TICKS);
		return BlockEntityPoses.beams();
	}

	/**
	 * An end portal block two blocks east of {@code base} and {@code height} blocks up, with the player at {@code base}
	 * facing east at {@code pitch}, once the client has the portal.
	 */
	static BlockPos endPortal(final ClientGameTestContext context, final TestServerContext server, final BlockPos base,
			final int height, final float pitch) {
		BlockPos portal = base.offset(2, height, 0);
		fill(server, portal, portal, "minecraft:end_portal");
		Vec3 feet = Vec3.atBottomCenterOf(base);
		server.runCommand(String.format(Locale.ROOT, "tp @a %.5f %.5f %.5f %.1f %.1f", feet.x, feet.y, feet.z, EAST, pitch));
		context.waitFor(client -> client.player.position().distanceTo(feet) < 1.0E-4
				&& Math.abs(client.player.getXRot() - pitch) < 1.0E-3
				&& client.level.getBlockEntity(portal) instanceof TheEndPortalBlockEntity);
		context.waitTicks(DRAW_TICKS);
		return portal;
	}

	/** The end portal surfaces drawn in the next few frames. */
	static List<PortalSurfaces.Surface> portalSurfaces(final ClientGameTestContext context) {
		PortalSurfaces.clear();
		context.waitTicks(DRAW_TICKS);
		return PortalSurfaces.surfaces();
	}

	static void removeBlock(final TestServerContext server, final BlockPos pos) {
		fill(server, pos, pos, "minecraft:air");
	}

	static void remove(final TestServerContext server, final BlockPos pos) {
		fill(server, pos.offset(-1, -1, -1), pos.offset(1, 0, 1), "minecraft:air");
	}

	/** Sets how many chunks the client renders, and tells the server; returns the previous number. */
	static int setRenderDistance(final ClientGameTestContext context, final int chunks) {
		int previous = context.computeOnClient(client -> client.options.renderDistance().get());
		context.runOnClient(client -> {
			client.options.renderDistance().set(chunks);
			client.options.broadcastOptions();
		});
		context.waitTicks(DRAW_TICKS);
		return previous;
	}
}
