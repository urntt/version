package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Courses for the pose features. They read the player's pose, box, and eye height on the client and on the server,
 * which computes them for its own player with its own version. Each course is built a few blocks east of
 * {@code base}, the block the player's feet were in on flat ground, away from the other scenarios' courses.
 */
@SuppressWarnings("UnstableApiUsage")
final class PoseScenarios {
	/** Ticks to give the pose to settle after the input or the place changed. */
	private static final int SETTLE_TICKS = 5;
	/** The length of the low gap and of the pool, in blocks. */
	private static final int LENGTH = 8;
	private static final float EAST = -90.0F;

	private PoseScenarios() {
	}

	/**
	 * The player sneaks on open ground.
	 *
	 * @return the pose, box height, and eye height while sneaking
	 */
	static Shape sneaking(final ClientGameTestContext context, final TestServerContext server) {
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		Shape shape = read(context, server);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		return shape;
	}

	/**
	 * A row of top slabs 1.5 blocks above the ground, starting two blocks ahead: the player sneaks towards it for two
	 * seconds. A sneaking player fits under it only while the crouching box is 1.5 blocks tall.
	 *
	 * @return how far the front of the player's box got under the slabs
	 */
	static double sneakUnderSlabs(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(16, 0, -8);
		clear(server, start);
		fill(server, start.offset(2, 1, -1), start.offset(2 + LENGTH, 1, 1), "minecraft:smooth_stone_slab[type=top]");
		teleport(context, server, new Vec3(start.getX() + 1.0, start.getY(), start.getZ() + 0.5), EAST);
		context.getInput().holdKey(options -> options.keyShift);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(40);
		double front = context.computeOnClient(client -> client.player.getBoundingBox().maxX);
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		return front - (start.getX() + 2);
	}

	/**
	 * A pool three blocks deep: the player stands on its floor, with the eyes under water, and sprints for a second.
	 *
	 * @return the pose, box height, and eye height while sprinting under water
	 */
	static Shape sprintUnderWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(16, 0, 0);
		clear(server, start);
		fill(server, start.offset(-1, -3, -1), start.offset(LENGTH, -1, 1), "minecraft:water");
		teleport(context, server, new Vec3(start.getX() + 0.5, start.getY() - 3, start.getZ() + 0.5), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keySprint);
		context.waitTicks(20);
		Shape shape = read(context, server);
		context.getInput().releaseKey(options -> options.keySprint);
		context.getInput().releaseKey(options -> options.keyUp);
		context.runOnClient(client -> client.player.setSprinting(false));
		return shape;
	}

	/**
	 * A tunnel one block high: the player is teleported into it. A player that fits nowhere else crawls, in the
	 * swimming pose, unless the version has no such pose.
	 *
	 * @return the pose and box height in the tunnel
	 */
	static Shape inLowTunnel(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(16, 0, 8);
		clear(server, start);
		fill(server, start.offset(0, 1, -1), start.offset(LENGTH, 1, 1), "minecraft:stone");
		fill(server, start.offset(0, 0, -1), start.offset(LENGTH, 0, -1), "minecraft:stone");
		fill(server, start.offset(0, 0, 1), start.offset(LENGTH, 0, 1), "minecraft:stone");
		// Not TestSupport.teleport: a player that does not fit is pushed towards open space, so the position the
		// player was sent to does not last.
		server.runCommand(String.format(Locale.ROOT, "tp @a %.5f %d %.5f %.1f 0", start.getX() + LENGTH / 2.0, start.getY(),
				start.getZ() + 0.5, EAST));
		context.waitTicks(SETTLE_TICKS);
		Shape shape = read(context, server);
		// Back out on open ground, standing.
		teleport(context, server, new Vec3(start.getX() - 2.5, start.getY(), start.getZ() + 0.5), EAST);
		context.waitTicks(SETTLE_TICKS);
		return shape;
	}

	/**
	 * How much of the walking input is left while the player walks east: around sneaking, see {@link #sneakWhileWalking};
	 * while flying with the sneak key held; and under slabs 1.5 blocks above the ground, where there is no room to stand,
	 * after letting go of the key.
	 */
	static Slowdown slowdown(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos start = base.offset(16, 0, -8);
		clear(server, start);
		teleport(context, server, new Vec3(start.getX() - 2.5, start.getY(), start.getZ() + 0.5), EAST);
		List<Double> walking = sneakWhileWalking(context);

		server.runCommand("gamemode creative @p");
		teleport(context, server, new Vec3(start.getX() - 2.5, start.getY() + 20.0, start.getZ() + 0.5), EAST);
		context.runOnClient(client -> {
			client.player.getAbilities().flying = true;
			client.player.onUpdateAbilities();
		});
		context.getInput().holdKey(options -> options.keyUp);
		context.getInput().holdKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		double flying = context.computeOnClient(client -> client.player.getAbilities().flying) ? inputAfterTick(context) : Double.NaN;
		context.getInput().releaseKey(options -> options.keyUp);
		context.getInput().releaseKey(options -> options.keyShift);
		server.runCommand("gamemode survival @p");

		fill(server, start.offset(2, 1, -1), start.offset(2 + LENGTH, 1, 1), "minecraft:smooth_stone_slab[type=top]");
		teleport(context, server, new Vec3(start.getX() + 1.0, start.getY(), start.getZ() + 0.5), EAST);
		context.getInput().holdKey(options -> options.keyShift);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyShift);
		context.waitTicks(SETTLE_TICKS);
		double underSlabs = inputAfterTick(context);
		context.getInput().releaseKey(options -> options.keyUp);
		// Back out on open ground, standing.
		teleport(context, server, new Vec3(start.getX() - 2.5, start.getY(), start.getZ() + 0.5), EAST);
		context.waitTicks(SETTLE_TICKS);
		return new Slowdown(walking, flying, underSlabs);
	}

	/**
	 * How much of the walking input is left in the two ticks after the sneak key goes down, and in the two after it comes up,
	 * while the player walks ahead.
	 */
	static List<Double> sneakWhileWalking(final ClientGameTestContext context) {
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(SETTLE_TICKS);
		context.getInput().holdKey(options -> options.keyShift);
		List<Double> inputs = new ArrayList<>(List.of(inputAfterTick(context), inputAfterTick(context)));
		context.getInput().releaseKey(options -> options.keyShift);
		inputs.addAll(List.of(inputAfterTick(context), inputAfterTick(context)));
		context.getInput().releaseKey(options -> options.keyUp);
		return inputs;
	}

	/** The forward input that the player moved with in the next tick, where 1 is walking. */
	private static double inputAfterTick(final ClientGameTestContext context) {
		context.waitTick();
		return context.computeOnClient(client -> client.player.zza / 0.98);
	}

	/** What {@link #slowdown} measures. */
	record Slowdown(List<Double> walking, double flying, double underSlabs) {
	}

	/**
	 * The player's pose, whether the player swims (which also changes how the player moves in water), the box height,
	 * and the eye height, on one side.
	 */
	record Side(Pose pose, boolean swimming, double height, double eyes) {
		static Side of(final Player player) {
			return new Side(player.getPose(), player.isSwimming(), player.getBbHeight(), player.getEyeHeight());
		}
	}

	/** The player's pose, box height, and eye height on the client and on the server. */
	record Shape(Side client, Side server) {
	}

	private static Shape read(final ClientGameTestContext context, final TestServerContext server) {
		Side client = context.computeOnClient(minecraft -> Side.of(minecraft.player));
		Side onServer = server.computeOnServer(minecraft -> Side.of(minecraft.getPlayerList().getPlayers().getFirst()));
		return new Shape(client, onServer);
	}

	/** Clears the space a course needs around {@code start}, from the ground up. */
	private static void clear(final TestServerContext server, final BlockPos start) {
		fill(server, start.offset(-4, 0, -3), start.offset(LENGTH + 2, 3, 3), "minecraft:air");
	}
}
