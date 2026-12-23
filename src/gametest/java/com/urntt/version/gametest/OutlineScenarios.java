package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.fill;

import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Blocks whose outline changed since 1.8.9 while their collision did not, and how the player aims at them: the shape a
 * look along a line meets, on both sides, what the crosshair is on, and the outline drawn around it.
 */
@SuppressWarnings("UnstableApiUsage")
final class OutlineScenarios {
	/** Blocks between the player and the block it looks at, from the west, and ticks for a look to reach the screen. */
	private static final double DISTANCE = 1.5;
	private static final int LOOK_TICKS = 3;

	/**
	 * A block state and its outline in 1.8.9, in sixteenths of a block. One in the air is a tripwire, whose outline only
	 * changed on the ground.
	 */
	record Case(String block, boolean inAir, VoxelShape old) {
		Case(final String block, final double... box) {
			this(block, false, Block.box(box[0], box[1], box[2], box[3], box[4], box[5]));
		}
	}

	static final List<Case> CROPS = List.of(
			new Case("wheat[age=0]", 0.0, 0.0, 0.0, 16.0, 4.0, 16.0),
			new Case("wheat[age=7]", 0.0, 0.0, 0.0, 16.0, 4.0, 16.0),
			new Case("carrots[age=7]", 0.0, 0.0, 0.0, 16.0, 4.0, 16.0),
			new Case("potatoes[age=4]", 0.0, 0.0, 0.0, 16.0, 4.0, 16.0),
			new Case("nether_wart[age=3]", 0.0, 0.0, 0.0, 16.0, 4.0, 16.0),
			new Case("melon_stem[age=3]", 6.0, 0.0, 6.0, 10.0, 8.0, 10.0),
			new Case("attached_melon_stem[facing=north]", 6.0, 0.0, 6.0, 10.0, 16.0, 10.0));

	static final List<Case> FENCES = List.of(
			new Case("oak_fence[north=true,west=true]", 0.0, 0.0, 0.0, 10.0, 16.0, 10.0),
			new Case("nether_brick_fence[south=true,west=true,east=true]", 0.0, 0.0, 6.0, 16.0, 16.0, 16.0),
			new Case("cobblestone_wall[north=low,south=low,up=false]", 5.0, 0.0, 0.0, 11.0, 13.0, 16.0),
			new Case("cobblestone_wall[east=low,west=low,up=false]", 0.0, 0.0, 5.0, 16.0, 13.0, 11.0),
			new Case("cobblestone_wall[north=low,east=low,up=true]", 4.0, 0.0, 0.0, 16.0, 16.0, 12.0));

	static final List<Case> WIRE = List.of(
			new Case("redstone_wire[north=none,south=none,west=none,east=none]", 0.0, 0.0, 0.0, 16.0, 1.0, 16.0),
			new Case("redstone_wire[north=up,south=none,west=none,east=side]", 0.0, 0.0, 0.0, 16.0, 1.0, 16.0));

	static final List<Case> SMALL = List.of(
			new Case("poppy", 4.8, 0.0, 4.8, 11.2, 9.6, 11.2),
			new Case("dandelion", 4.8, 0.0, 4.8, 11.2, 9.6, 11.2),
			new Case("brown_mushroom", 4.8, 0.0, 4.8, 11.2, 6.4, 11.2),
			new Case("oak_sapling", 1.6, 0.0, 1.6, 14.4, 12.8, 14.4),
			new Case("short_grass", 1.6, 0.0, 1.6, 14.4, 12.8, 14.4),
			new Case("fern", 1.6, 0.0, 1.6, 14.4, 12.8, 14.4),
			new Case("dead_bush", 1.6, 0.0, 1.6, 14.4, 12.8, 14.4),
			new Case("torch", 6.4, 0.0, 6.4, 9.6, 9.6, 9.6),
			new Case("wall_torch[facing=east]", 0.0, 3.2, 5.6, 4.8, 12.8, 10.4),
			new Case("redstone_wall_torch[facing=north]", 5.6, 3.2, 11.2, 10.4, 12.8, 16.0),
			new Case("lever[face=floor,facing=north]", 4.0, 0.0, 4.0, 12.0, 9.6, 12.0),
			new Case("lever[face=ceiling,facing=north]", 4.0, 6.4, 4.0, 12.0, 16.0, 12.0),
			new Case("lever[face=wall,facing=west]", 10.0, 3.2, 5.0, 16.0, 12.8, 11.0),
			new Case("tripwire_hook[facing=south]", 5.0, 3.2, 0.0, 11.0, 12.8, 6.0),
			new Case("tripwire", 0.0, 0.0, 0.0, 16.0, 1.5, 16.0),
			new Case("tripwire[attached=true]", 0.0, 0.0, 0.0, 16.0, 1.5, 16.0),
			new Case("tripwire", true, Block.column(16.0, 0.0, 8.0)),
			new Case("tripwire[attached=true]", true, Block.column(16.0, 1.0, 2.5)),
			new Case("rail[shape=ascending_east]", 0.0, 0.0, 0.0, 16.0, 10.0, 16.0),
			new Case("vine[east=true,up=true]", 15.0, 0.0, 0.0, 16.0, 16.0, 16.0),
			new Case("vine[north=true,west=true]", 0.0, 0.0, 0.0, 16.0, 16.0, 16.0));

	private OutlineScenarios() {
	}

	/** Places {@code block} at {@code pos} exactly as it is, without what it would need around it to stay. */
	static void place(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos,
			final Case block) {
		fill(server, pos.below(), pos.below(), block.inAir() ? "minecraft:air" : "minecraft:grass_block");
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:%s strict", pos.getX(), pos.getY(), pos.getZ(),
				block.block()));
		context.waitTicks(2);
	}

	/** The shape the player's look meets at a block, on the client and on the server. */
	record Aimed(VoxelShape client, VoxelShape server) {
	}

	static Aimed aimed(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos) {
		VoxelShape client = clientAimed(context, pos);
		VoxelShape onServer = server.computeOnServer(minecraft -> {
			Player player = CombatScenarios.player(minecraft);
			return aimed(player, player.level(), pos);
		});
		return new Aimed(client, onServer);
	}

	/** The shape the player's look meets at a block on the client. */
	static VoxelShape clientAimed(final ClientGameTestContext context, final BlockPos pos) {
		return context.computeOnClient(minecraft -> aimed(minecraft.player, minecraft.level, pos));
	}

	private static VoxelShape aimed(final Player player, final Level level, final BlockPos pos) {
		Vec3 eyes = player.getEyePosition();
		return new ClipContext(eyes, eyes.add(player.getViewVector(1.0F)), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE,
				player).getBlockShape(level.getBlockState(pos), level, pos);
	}

	/** Whether the crosshair is on the block, and the outline drawn around it then, or an empty shape. */
	record Look(boolean target, VoxelShape drawn) {
	}

	/** Looks at a point of the block at {@code pos}, in sixteenths of a block, from the west. */
	static Look look(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos, final double x,
			final double y, final double z) {
		server.runCommand(String.format(Locale.ROOT, "execute anchored eyes run tp @a %.4f %d %.4f facing %.5f %.5f %.5f", pos.getX() - DISTANCE,
				pos.getY(), pos.getZ() + 0.5, pos.getX() + x / 16.0, pos.getY() + y / 16.0, pos.getZ() + z / 16.0));
		context.waitFor(client -> Math.abs(client.player.getX() - (pos.getX() - DISTANCE)) < 1.0E-3 && client.player.onGround());
		context.waitTicks(LOOK_TICKS);
		return context.computeOnClient(client -> {
			boolean target = client.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
					&& hit.getBlockPos().equals(pos);
			BlockOutlineRenderState outline = client.gameRenderer.gameRenderState().levelRenderState.blockOutlineRenderState;
			return new Look(target, outline != null && outline.pos().equals(pos) ? outline.shape() : Shapes.empty());
		});
	}
}
