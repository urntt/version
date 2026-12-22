package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.teleport;

import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Scenarios for when the player's arm swings: after using items in the air, on entities, and on blocks, after dropping
 * items, and after clicks during an item's use.
 */
@SuppressWarnings("UnstableApiUsage")
final class SwingScenarios {
	private static final float EAST = -90.0F;
	/** Ticks in which a swing starts, also one the server sends, and less than a lit creeper takes to explode. */
	private static final int WATCH_TICKS = 8;
	/** Ticks a shield takes to be raised and the first-person view to settle. */
	private static final int SETTLE_TICKS = 10;
	/** An item whose use has no first-person pose, because the player looks through it. */
	static final String SPYGLASS = "minecraft:spyglass";
	private static final String MOB = "version_swing_mob";

	private SwingScenarios() {
	}

	/** Whether the client drew a swing of the player's arm, and whether the server's player swung. */
	record Swing(boolean drawn, boolean onServer) {
	}

	/** Runs {@code action} once the arm is still on both sides, and watches it afterwards. */
	private static Swing swingAfter(final ClientGameTestContext context, final TestServerContext server, final Runnable action) {
		context.waitFor(client -> client.player.getCurrentSwing() == null);
		while (swingsOnServer(server)) {
			context.waitTick();
		}
		action.run();
		boolean drawn = false;
		boolean onServer = false;
		for (int tick = 0; tick < WATCH_TICKS; tick++) {
			context.waitTick();
			drawn |= swingsOnClient(context);
			onServer |= swingsOnServer(server);
		}
		return new Swing(drawn, onServer);
	}

	/** Runs {@code action} once the arm is still, and returns whether the client draws a swing afterwards. */
	static boolean drawnAfter(final ClientGameTestContext context, final Runnable action) {
		context.waitFor(client -> client.player.getCurrentSwing() == null);
		action.run();
		boolean drawn = false;
		for (int tick = 0; tick < WATCH_TICKS; tick++) {
			context.waitTick();
			drawn |= swingsOnClient(context);
		}
		return drawn;
	}

	private static boolean swingsOnClient(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.player.getCurrentSwing() != null);
	}

	private static boolean swingsOnServer(final TestServerContext server) {
		return server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).getCurrentSwing() != null);
	}

	private static void pressUse(final ClientGameTestContext context) {
		context.getInput().pressKey(options -> options.keyUse);
	}

	/**
	 * The swings after throwing a snowball, casting and reeling in a fishing rod, feeding a calf, which the client
	 * predicts, feeding a cow, which only the server decides, lighting a creeper, clicking a note block, and putting beef
	 * on a campfire right after throwing a snowball, which only the server decides too.
	 */
	record UseSwings(Swing snowball, Swing cast, Swing reel, Swing calf, Swing cow, Swing creeper, Swing noteBlock,
			Swing campfire) {
	}

	/** Uses items at {@code spot}, facing east, on what is two blocks away at eye level. */
	static UseSwings useSwings(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:snowball 2");
		Swing snowball = swingAfter(context, server, () -> pressUse(context));
		check(context.computeOnClient(client -> client.player.getMainHandItem().getCount()) == 1, "the snowball should be thrown");
		CombatScenarios.holdItem(context, server, "minecraft:fishing_rod");
		Swing cast = swingAfter(context, server, () -> pressUse(context));
		check(context.computeOnClient(client -> client.player.fishing != null), "the fishing rod should be cast");
		Swing reel = swingAfter(context, server, () -> pressUse(context));
		check(context.computeOnClient(client -> client.player.fishing == null), "the fishing rod should be reeled in");
		Swing calf = swingAfterUseOn(context, server, spot, "cow", 1.3, "Age:-24000,", "minecraft:wheat");
		Swing cow = swingAfterUseOn(context, server, spot, "cow", 1.0, "", "minecraft:wheat");
		Swing creeper = swingAfterUseOn(context, server, spot, "creeper", 1.0, "", "minecraft:flint_and_steel");

		BlockPos target = spot.offset(2, 1, 0);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		place(context, server, target, "minecraft:note_block");
		Swing noteBlock = swingAfter(context, server, () -> pressUse(context));
		fill(server, target, target, "minecraft:air");
		// A campfire is too low to be at eye level, except for a player on a slab.
		fill(server, spot, spot, "minecraft:smooth_stone_slab");
		teleport(context, server, Vec3.atBottomCenterOf(spot).add(0.0, 0.5, 0.0), EAST);
		place(context, server, target.above(), "minecraft:campfire");
		CombatScenarios.holdItem(context, server, "minecraft:snowball");
		pressUse(context);
		context.waitTick();
		Swing campfire = swingAfter(context, server, () -> {
			server.runCommand("item replace entity @p weapon.mainhand with minecraft:beef");
			context.waitFor(client -> client.player.getMainHandItem().is(Items.BEEF));
			pressUse(context);
		});
		check(server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).getMainHandItem().isEmpty()),
				"the beef should be on the campfire");
		fill(server, target.above(), target.above(), "minecraft:air");
		fill(server, spot, spot, "minecraft:air");
		server.runCommand("kill @e[type=minecraft:item]");
		return new UseSwings(snowball, cast, reel, calf, cow, creeper, noteBlock, campfire);
	}

	private static void place(final ClientGameTestContext context, final TestServerContext server, final BlockPos pos,
			final String block) {
		fill(server, pos, pos, "minecraft:air");
		context.waitFor(client -> client.level.getBlockState(pos).isAir());
		fill(server, pos, pos, block);
		context.waitFor(client -> !client.level.getBlockState(pos).isAir()
				&& client.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(pos));
	}

	/** The swing after using {@code item} on a mob without AI two blocks east of {@code spot}, {@code height} above it. */
	private static Swing swingAfterUseOn(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos spot, final String mob, final double height, final String data, final String item) {
		CombatScenarios.holdItem(context, server, item);
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:%s %.1f %.1f %.1f {%sNoAI:1b,Silent:1b,Tags:[\"%s\"]}", mob,
				spot.getX() + 2.5, spot.getY() + height, spot.getZ() + 0.5, data, MOB));
		context.waitFor(client -> client.hitResult instanceof EntityHitResult);
		Swing swing = swingAfter(context, server, () -> pressUse(context));
		server.runOnServer(minecraft -> minecraft.overworld().getEntitiesOfClass(LivingEntity.class,
				new AABB(spot).inflate(8.0), entity -> entity.entityTags().contains(MOB)).forEach(Entity::discard));
		context.waitFor(client -> !(client.hitResult instanceof EntityHitResult));
		return swing;
	}

	/** The swings after dropping an item with the drop key and out of the inventory screen's hotbar. */
	record DropSwings(Swing key, Swing slot) {
	}

	static DropSwings dropSwings(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:dirt 2");
		Swing key = swingAfter(context, server, () -> context.getInput().pressKey(options -> options.keyDrop));
		check(context.computeOnClient(client -> client.player.getMainHandItem().getCount()) == 1, "the key should drop one dirt");
		Swing slot = swingAfter(context, server, () -> context.runOnClient(client -> client.gameMode.handleContainerInput(
				client.player.inventoryMenu.containerId,
				InventoryMenu.USE_ROW_SLOT_START + client.player.getInventory().getSelectedSlot(), 0, ContainerInput.THROW,
				client.player)));
		check(context.computeOnClient(client -> client.player.getMainHandItem().isEmpty()), "the slot should drop the other dirt");
		server.runCommand("kill @e[type=minecraft:item]");
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return new DropSwings(key, slot);
	}

	/**
	 * What a click of the attack key did while the player used an item.
	 *
	 * @param stillUsing whether the server's player still used the item afterwards
	 * @param damage the health the husk in the crosshair lost
	 * @param turn the largest turn of the item in first person, in radians
	 */
	record ClickSwing(Swing swing, boolean stillUsing, float damage, double turn) {
	}

	/** Clicks at a husk two blocks east of {@code spot} while the player there uses {@code item}. */
	static ClickSwing clickWhileUsing(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final String item) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, item);
		CombatScenarios.summonHusk(server, spot.east(2), CombatScenarios.TARGET);
		context.waitFor(client -> client.hitResult instanceof EntityHitResult);
		float health = server.computeOnServer(minecraft -> CombatScenarios.husk(minecraft, CombatScenarios.TARGET).getHealth());
		FirstPersonPoses.clear();
		context.getInput().holdKey(options -> options.keyUse);
		context.waitFor(client -> client.player.isUsingItem());
		context.waitTicks(SETTLE_TICKS);
		Swing swing = swingAfter(context, server, () -> context.getInput().pressKey(options -> options.keyAttack));
		boolean using = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).isUsingItem());
		double turn = item.equals(SPYGLASS) ? 0.0 : FirstPersonPoses.largestTurn(FirstPersonPoses.poses());
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitFor(client -> !client.player.isUsingItem());
		float damage = health - server.computeOnServer(minecraft ->
				CombatScenarios.husk(minecraft, CombatScenarios.TARGET).getHealth());
		CombatScenarios.remove(server, CombatScenarios.TARGET);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return new ClickSwing(swing, using, damage, turn);
	}
}
