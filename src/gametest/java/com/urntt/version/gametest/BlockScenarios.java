package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Courses for the block shape features, each in its own spot east of {@code base}, the block the player's feet were in
 * on flat ground. The shapes are read the way the game reads them: with the player as the collision context, on the
 * client and on the server.
 */
@SuppressWarnings("UnstableApiUsage")
final class BlockScenarios {
	private static final float EAST = -90.0F;
	/** Ticks to walk or settle for, and to walk into a ladder, while climbing less than the column's height. */
	private static final int WALK_TICKS = 20;
	private static final int LADDER_TICKS = 10;
	/** Half a player's width. */
	private static final double HALF_WIDTH = 0.3;

	private BlockScenarios() {
	}

	/** A block's collision on the client and on the server, and its outline on the client. */
	record Shapes(VoxelShape clientCollision, VoxelShape serverCollision, VoxelShape clientOutline) {
	}

	/** Places {@code block}, a block state such as {@code minecraft:ladder[facing=west]}, at {@code pos} and reads its shapes. */
	static Shapes place(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos,
			final String block) {
		fill(server, pos, pos, block);
		context.waitFor(client -> !client.level.getBlockState(pos).isAir());
		context.waitTicks(2);
		return read(context, server, pos);
	}

	/** Reads the shapes of the block at {@code pos}, with the player as the context. */
	static Shapes read(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos) {
		VoxelShape[] client = context.computeOnClient(minecraft -> {
			BlockState state = minecraft.level.getBlockState(pos);
			CollisionContext with = CollisionContext.of(minecraft.player);
			return new VoxelShape[] {state.getCollisionShape(minecraft.level, pos, with), state.getShape(minecraft.level, pos, with)};
		});
		VoxelShape onServer = server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Player player = minecraft.getPlayerList().getPlayers().getFirst();
			return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(player));
		});
		return new Shapes(client[0], onServer, client[1]);
	}

	/** The collision of the block at {@code pos} for a boat summoned beside it on the server. */
	static VoxelShape forBoat(final TestServerContext server, final BlockPos pos) {
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:oak_boat %d %d %d", pos.getX() + 3, pos.getY() + 2,
				pos.getZ()));
		try {
			return server.computeOnServer(minecraft -> {
				ServerLevel level = minecraft.overworld();
				Entity boat = level.getEntitiesOfClass(AbstractBoat.class, new AABB(pos).inflate(6.0)).getFirst();
				return level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.of(boat));
			});
		} finally {
			server.runCommand("kill @e[type=minecraft:oak_boat]");
		}
	}

	/** A spot cleared from the ground up, {@code index} spots east of the first, along a row south of the start. */
	static BlockPos spot(final TestServerContext server, final BlockPos base, final int index) {
		BlockPos spot = base.offset(4 + 5 * index, 0, 6);
		fill(server, spot.offset(-2, 0, -2), spot.offset(2, 3, 2), "minecraft:air");
		return spot;
	}

	/**
	 * A column of ladders on a stone wall to their east: the player walks into the lowest for half a second, climbing as
	 * it does.
	 *
	 * @return how far the east side of the player's box got into the ladder's block
	 */
	static double intoLadder(final ClientGameTestContext context, final TestServerContext server, final BlockPos ladder) {
		teleport(context, server, Vec3.atBottomCenterOf(ladder), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(LADDER_TICKS);
		double reached = context.computeOnClient(client -> client.player.getBoundingBox().maxX) - ladder.getX();
		context.getInput().releaseKey(options -> options.keyUp);
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %d %.1f %.1f 0", ladder.getX() - 1.5, ladder.getY(),
				ladder.getZ() + 0.5, EAST));
		context.waitFor(client -> client.player.onGround() && client.player.getX() < ladder.getX() - 1.0);
		return reached;
	}

	/**
	 * A block the player can stand on or in, such as farmland or a cauldron: the player is placed a little above its
	 * center and lands.
	 *
	 * @return the height of the player's feet above the block's bottom
	 */
	static double standingHeight(final ClientGameTestContext context, final TestServerContext server, final BlockPos block) {
		server.runCommand(String.format(Locale.ROOT, "tp @a %.1f %.1f %.1f %.1f 0", block.getX() + 0.5, block.getY() + 1.2,
				block.getZ() + 0.5, EAST));
		context.waitFor(client -> client.player.onGround()
				&& Math.abs(client.player.getX() - (block.getX() + 0.5)) < 1.0E-3);
		context.waitTicks(WALK_TICKS);
		double height = context.computeOnClient(client -> client.player.getY()) - block.getY();
		teleport(context, server, Vec3.atBottomCenterOf(block.west(2)), EAST);
		return height;
	}

	/** The shape {@code block} has with the current rules, as the game builds it without a level. */
	static VoxelShape currentShape(final ClientGameTestContext context, final String block) {
		return context.computeOnClient(client -> parse(block).getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
	}

	private static BlockState parse(final String block) {
		try {
			return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK, block, false).blockState();
		} catch (CommandSyntaxException error) {
			throw new IllegalArgumentException(block, error);
		}
	}

	/**
	 * A glass pane that connects to nothing: the player walks east past it for a second, with the box clear of the post
	 * in the middle but over the half of the block on the south.
	 *
	 * @return how far east of the pane's block the player's center got
	 */
	static double pastLonePane(final ClientGameTestContext context, final TestServerContext server, final BlockPos pane) {
		teleport(context, server, new Vec3(pane.getX() - 1.5, pane.getY(), pane.getZ() + 0.6 + HALF_WIDTH), EAST);
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(WALK_TICKS);
		double reached = context.computeOnClient(client -> client.player.getX()) - pane.getX();
		context.getInput().releaseKey(options -> options.keyUp);
		teleport(context, server, Vec3.atBottomCenterOf(pane.west(2)), EAST);
		return reached;
	}
}
