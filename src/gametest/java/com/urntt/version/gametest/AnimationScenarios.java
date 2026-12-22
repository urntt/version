package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.mixin.animation.ItemStackRenderStateAccessor;
import com.urntt.version.client.mixin.animation.LayerRenderStateAccessor;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Vector3f;

/**
 * Scenarios for the animation features: the display transforms the game resolves for held items, mannequins that hold
 * a stick, and the offsets avatars are drawn at.
 */
@SuppressWarnings("UnstableApiUsage")
final class AnimationScenarios {
	private static final float EAST = -90.0F;
	/** Points of an item's model, in its own space from 0 to 1: two corners, the middle of both faces, and the center. */
	private static final Vector3f[] PROBES = {new Vector3f(0.0F, 0.0F, 0.5F), new Vector3f(1.0F, 1.0F, 0.5F),
		new Vector3f(0.5F, 0.5F, 0.0F), new Vector3f(0.5F, 0.5F, 1.0F), new Vector3f(0.5F, 0.5F, 0.5F)};
	static final String WIDE_CROUCHING = "version_wide_crouching";
	static final String SLIM_CROUCHING = "version_slim_crouching";
	static final String WIDE_STANDING = "version_wide_standing";
	/** Frames to wait for poses drawn with the current settings. */
	private static final int DRAW_TICKS = 3;
	/** Ticks in which a lowered hand is back up, less than it takes until a held use key uses an item again. */
	private static final int DIP_TICKS = 3;

	/** Ticks in which a command's change arrives and lowers the hand. */
	private static final int CHANGE_TICKS = 8;
	/** How far the player looks up while blocking, in degrees. */
	static final float BLOCKING_LOOK_UP = 25.0F;
	private static final int BLOCK_TICKS = 20;

	/** Ticks after which a bow is drawn fully and the first-person view has settled. */
	private static final int BOW_TICKS = 40;

	private AnimationScenarios() {
	}

	/** A display transform as a model file writes it: rotation in degrees, translation in sixteenths, and scale. */
	static ItemTransform transform(final float rotationX, final float rotationY, final float rotationZ,
			final float translationX, final float translationY, final float translationZ, final float scale) {
		return new ItemTransform(new Vector3f(rotationX, rotationY, rotationZ),
				new Vector3f(translationX, translationY, translationZ).mul(1.0F / 16.0F), new Vector3f(scale));
	}

	/** Where {@code transform}, applied as the game applies it in a hand, puts the probe points. */
	static Vector3f[] points(final ItemTransform transform, final boolean leftHand) {
		PoseStack pose = new PoseStack();
		transform.apply(leftHand, pose.last());
		Vector3f[] points = new Vector3f[PROBES.length];
		for (int index = 0; index < PROBES.length; index++) {
			points[index] = pose.last().pose().transformPosition(new Vector3f(PROBES[index]));
		}
		return points;
	}

	/** Where the display transforms the game resolves for each of {@code items} in {@code display} put the probe points. */
	static List<Vector3f[]> heldPoints(final ClientGameTestContext context, final List<String> items,
			final ItemDisplayContext display) {
		return context.computeOnClient(client -> items.stream().map(item -> {
			ItemStackRenderState state = new ItemStackRenderState();
			ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(item)));
			client.getItemModelResolver().updateForTopItem(state, stack, display, client.level, client.player, 0);
			ItemStackRenderState.LayerRenderState layer = ((ItemStackRenderStateAccessor) state).version$getLayers()[0];
			return points(((LayerRenderStateAccessor) layer).version$getItemTransform(), display.leftHand());
		}).toList());
	}

	/**
	 * How far {@code item} in the left hand is from the mirror image of the right hand's, at the probe points in the
	 * middle of its thickness.
	 */
	static double mirrorError(final ClientGameTestContext context, final String item, final ItemDisplayContext right,
			final ItemDisplayContext left) {
		Vector3f[] rightPoints = heldPoints(context, List.of(item), right).getFirst();
		Vector3f[] leftPoints = heldPoints(context, List.of(item), left).getFirst();
		double largest = 0.0;
		for (int index = 0; index < PROBES.length; index++) {
			if (PROBES[index].z() == 0.5F) {
				largest = Math.max(largest, new Vector3f(rightPoints[index]).mul(-1.0F, 1.0F, 1.0F).distance(leftPoints[index]));
			}
		}
		return largest;
	}

	/** The largest distance between matching points, in blocks. */
	static double distance(final Vector3f[] first, final Vector3f[] second) {
		double largest = 0.0;
		for (int index = 0; index < first.length; index++) {
			largest = Math.max(largest, first[index].distance(second[index]));
		}
		return largest;
	}

	/** The model's center among the probe points. */
	static Vector3f center(final Vector3f[] points) {
		return points[PROBES.length - 1];
	}

	/** Network ids of the three mannequins that {@link #summonMannequins} puts in front of the player. */
	record Mannequins(int wideCrouching, int slimCrouching, int wideStanding) {
	}

	/**
	 * Puts the player at {@code base} facing east, and three mannequins three blocks east of it, holding a stick in their
	 * right hands: a crouching one with wide arms, a crouching one with slim arms, and a standing one with wide arms.
	 */
	static Mannequins summonMannequins(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		summon(server, base.offset(3, 0, -1), WIDE_CROUCHING, "wide", "crouching");
		summon(server, base.offset(3, 0, 0), SLIM_CROUCHING, "slim", "crouching");
		summon(server, base.offset(3, 0, 1), WIDE_STANDING, "wide", "standing");
		Mannequins mannequins = new Mannequins(id(server, WIDE_CROUCHING), id(server, SLIM_CROUCHING), id(server, WIDE_STANDING));
		context.waitFor(client -> client.level.getEntity(mannequins.wideCrouching()) != null
				&& client.level.getEntity(mannequins.slimCrouching()) != null
				&& client.level.getEntity(mannequins.wideStanding()) != null);
		return mannequins;
	}

	private static void summon(final TestServerContext server, final BlockPos pos, final String tag, final String model,
			final String pose) {
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:mannequin %.1f %d %.1f {Tags:[\"%s\"],"
				+ "profile:{texture:\"minecraft:entity/player/%s/%s\",model:\"%s\"},pose:\"%s\",immovable:1b,"
				+ "Rotation:[90.0f,0.0f],equipment:{mainhand:{id:\"minecraft:stick\"}}}", pos.getX() + 0.5, pos.getY(),
				pos.getZ() + 0.5, tag, model, model.equals("slim") ? "alex" : "steve", model, pose));
	}

	private static int id(final TestServerContext server, final String tag) {
		return server.computeOnServer(minecraft -> {
			Entity player = minecraft.getPlayerList().getPlayers().getFirst();
			return player.level().getEntitiesOfClass(Mannequin.class, new AABB(player.blockPosition()).inflate(8.0),
					mannequin -> mannequin.entityTags().contains(tag)).getFirst().getId();
		});
	}

	static void removeMannequins(final TestServerContext server) {
		server.runCommand("kill @e[type=minecraft:mannequin]");
	}

	/** The poses of the mannequins' right hands and sticks in the frames drawn next. */
	static HeldItemPoses.Pose[] handPoses(final ClientGameTestContext context, final Mannequins mannequins) {
		HeldItemPoses.clear();
		context.waitTicks(DRAW_TICKS);
		HeldItemPoses.Pose[] poses = {HeldItemPoses.of(mannequins.wideCrouching()), HeldItemPoses.of(mannequins.slimCrouching()),
			HeldItemPoses.of(mannequins.wideStanding())};
		for (HeldItemPoses.Pose pose : poses) {
			check(pose != null, "every mannequin's held stick should have been drawn");
		}
		return poses;
	}

	/**
	 * The lowest height of the first-person main hand (1 is up) in the ticks after using a sword that blocks, a bow, a
	 * fishing rod, and one of two snowballs in survival mode, and after clicking a block with a stick in creative mode.
	 */
	record UseDips(float sword, float bow, float rod, float snowball, float stickOnBlock) {
	}

	/** Uses items at {@code spot}, facing east, with nothing in reach except, for the stick, stone two blocks away. */
	static UseDips useDips(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		float sword = useDip(context, server, "minecraft:iron_sword");
		server.runCommand("give @p minecraft:arrow");
		float bow = useDip(context, server, "minecraft:bow");
		float rod = useDip(context, server, "minecraft:fishing_rod");
		server.runCommand("kill @e[type=minecraft:fishing_bobber]");
		float snowball = useDip(context, server, "minecraft:snowball 2");
		BlockPos stone = spot.offset(2, 1, 0);
		server.runCommand("gamemode creative @a");
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:stone", stone.getX(), stone.getY(), stone.getZ()));
		context.waitFor(client -> client.player.hasInfiniteMaterials() && client.hitResult instanceof BlockHitResult hit
				&& hit.getBlockPos().equals(stone));
		float stick = useDip(context, server, "minecraft:stick");
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d minecraft:air", stone.getX(), stone.getY(), stone.getZ()));
		server.runCommand("gamemode survival @a");
		server.runCommand("clear @p");
		context.waitFor(client -> !client.player.hasInfiniteMaterials() && client.player.getInventory().isEmpty());
		return new UseDips(sword, bow, rod, snowball, stick);
	}

	/** The turn, scale, and stretch of the first-person pose of a bow the player at {@code spot} has drawn fully. */
	static Matrix3f drawnBowPose(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		// The arrow would go to the empty hand, so the bow comes first.
		CombatScenarios.holdItem(context, server, "minecraft:bow");
		server.runCommand("give @p minecraft:arrow");
		context.waitFor(client -> client.player.getInventory().contains(new ItemStack(Items.ARROW))
				&& CombatScenarios.mainHandHeight(client) == 1.0F);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitFor(client -> client.player.isUsingItem());
		context.waitTicks(BOW_TICKS);
		FirstPersonPoses.clear();
		context.waitTicks(DRAW_TICKS);
		FirstPersonPoses.Pose drawn = FirstPersonPoses.poses().getLast();
		check(drawn.using() && drawn.swing() == 0.0F, "the bow should be drawn in use and without a swing");
		// Another item in the hand stops the use without shooting the arrow.
		server.runCommand("clear @p");
		context.waitFor(client -> !client.player.isUsingItem() && client.player.getInventory().isEmpty());
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(DIP_TICKS);
		return drawn.stretched();
	}

	private static float useDip(final ClientGameTestContext context, final TestServerContext server, final String item) {
		CombatScenarios.holdItem(context, server, item);
		context.waitFor(client -> !client.player.getMainHandItem().isEmpty() && CombatScenarios.mainHandHeight(client) == 1.0F);
		context.getInput().holdKey(options -> options.keyUse);
		float lowest = 1.0F;
		for (int tick = 0; tick < DIP_TICKS; tick++) {
			context.waitTick();
			lowest = Math.min(lowest, context.computeOnClient(CombatScenarios::mainHandHeight));
		}
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(DIP_TICKS);
		return lowest;
	}

	/**
	 * The lowest height of the first-person main hand (1 is up) in the ticks after the item in it changed: its count, its
	 * name, its wear, and its kind, and after switching to a slot with the same item that is more worn.
	 */
	record ItemChanges(float count, float name, float wear, float otherItem, float otherSlot) {
	}

	static ItemChanges itemChanges(final ClientGameTestContext context, final TestServerContext server) {
		float count = changeDip(context, server, "minecraft:dirt 5", "minecraft:dirt 6");
		float name = changeDip(context, server, "minecraft:dirt 5", "minecraft:dirt[minecraft:custom_name=\"Earth\"] 5");
		float wear = changeDip(context, server, "minecraft:iron_shovel", "minecraft:iron_shovel[minecraft:damage=3]");
		float otherItem = changeDip(context, server, "minecraft:dirt 5", "minecraft:stone 5");
		CombatScenarios.holdItem(context, server, "minecraft:iron_shovel");
		server.runCommand("item replace entity @p hotbar.1 with minecraft:iron_shovel[minecraft:damage=3]");
		context.waitFor(client -> !client.player.getInventory().getItem(1).isEmpty()
				&& CombatScenarios.mainHandHeight(client) == 1.0F);
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		float otherSlot = lowestHand(context);
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		server.runCommand("clear @p");
		context.waitFor(client -> client.player.getInventory().isEmpty());
		return new ItemChanges(count, name, wear, otherItem, otherSlot);
	}

	private static float changeDip(final ClientGameTestContext context, final TestServerContext server, final String before,
			final String after) {
		CombatScenarios.holdItem(context, server, before);
		context.waitFor(client -> CombatScenarios.mainHandHeight(client) == 1.0F);
		ItemStack held = context.computeOnClient(client -> client.player.getMainHandItem().copy());
		server.runCommand("item replace entity @p weapon.mainhand with " + after);
		float lowest = 1.0F;
		for (int tick = 0; tick < CHANGE_TICKS; tick++) {
			context.waitTick();
			lowest = Math.min(lowest, context.computeOnClient(CombatScenarios::mainHandHeight));
		}
		check(context.computeOnClient(client -> !ItemStack.matches(held, client.player.getMainHandItem())), "the client should "
				+ "have received " + after);
		return lowest;
	}

	private static float lowestHand(final ClientGameTestContext context) {
		float lowest = 1.0F;
		for (int tick = 0; tick < DIP_TICKS; tick++) {
			context.waitTick();
			lowest = Math.min(lowest, context.computeOnClient(CombatScenarios::mainHandHeight));
		}
		context.waitTicks(DIP_TICKS);
		return lowest;
	}

	/** The pose of the player's own right hand, drawn from outside, while blocking with {@code item} and looking up. */
	static HeldItemPoses.Pose blockingPose(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot, final String item) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		context.runOnClient(client -> {
			client.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			client.player.setXRot(-BLOCKING_LOOK_UP);
		});
		CombatScenarios.holdItem(context, server, item);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitFor(client -> client.player.isUsingItem());
		// A shield is raised after a few ticks, and the body turns to where the head looks.
		context.waitTicks(BLOCK_TICKS);
		HeldItemPoses.clear();
		context.waitTicks(DRAW_TICKS);
		HeldItemPoses.Pose pose = context.computeOnClient(client -> HeldItemPoses.of(client.player.getId()));
		check(pose != null, "the player's own hand should have been drawn");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitFor(client -> !client.player.isUsingItem());
		context.runOnClient(client -> {
			client.options.setCameraType(CameraType.FIRST_PERSON);
			client.player.setXRot(0.0F);
		});
		server.runCommand("clear @p");
		context.waitFor(client -> client.player.getInventory().isEmpty());
		return pose;
	}

	/** The vertical offset the game draws the entity with network id {@code id}, or the local player for -1, at. */
	static double renderOffsetY(final ClientGameTestContext context, final int id) {
		return context.computeOnClient(client -> {
			Entity entity = id < 0 ? client.player : client.level.getEntity(id);
			EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
			EntityRenderState state = dispatcher.extractEntity(entity, 1.0F);
			return dispatcher.getRenderer(state).getRenderOffset(state).y();
		});
	}
}
