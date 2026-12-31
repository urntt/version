package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.FoodDataAccessor;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the features about hunger, farmland, mobs, respawning, and crafting on the integrated server, each in both of its
 * versions.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionMobsGameTest implements FabricClientGameTest {
	private static final int FIGHT_TICKS = 220;
	/** So long, a grown zombie has caught fire at noon, as each tick has a chance of 4%. */
	private static final int SUN_TICKS = 300;
	private static final double HEALTH = 1000.0;
	/** A bit less than half of the reach of a skeleton, from where on it does not always back off. */
	private static final double AWAY = 6.5;
	/** An arrow of a skeleton with full power has twice as much and a bit for the difficulty, give or take. */
	private static final double FULL_DAMAGE = 1.7;
	private static final int PROTECTED_TICKS = 60;

	private static final Shots SHOTS = new Shots();

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Arrow arrow && SHOTS.skeleton != null && arrow.getOwner() == SHOTS.skeleton) {
				SHOTS.note(arrow);
			}
		});
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("difficulty normal");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule natural_health_regeneration false");
			BlockPos base = TestSupport.feet(context);

			checkExhaustion(context, server, base);
			compare(context, Features.TRAMPLING, "what a chicken, a pig, and a player leave of farmland, and a pig without the rule for griefing, and how "
					+ "that hurts it", () -> server.computeOnServer(minecraft -> trample(minecraft, base.east(3).below())),
					"dirt, dirt, dirt, farmland 0", "farmland, dirt, dirt, farmland 7");
			checkRecipe(context, server, base);
			server.runCommand("gamemode creative @a");
			checkSkeletons(context, server, base.south(20));
			server.runCommand("time set noon");
			compare(context, Features.BABY_ZOMBIE_SUN, "whether a grown zombie and a baby burn at noon", () -> burn(context, server, base.south(20)),
					"true false", "true true");
			server.runCommand("gamemode survival @a");
			compare(context, Features.RESPAWN_PROTECTION, "whether a cactus and a fall hurt 10 ticks after a respawn, and 70 ticks after it, and the void",
					() -> hurtAfterRespawn(context, server), "false false, true, true", "true true, true, true");
		}
		TestSupport.resetConfig(context);
	}

	private static void checkExhaustion(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		compare(context, Features.EXHAUSTION, "what a jump and one while sprinting cost", () -> exhaust(server, player -> {
			player.setSprinting(false);
			player.jumpFromGround();
		}, player -> {
			player.setSprinting(true);
			player.jumpFromGround();
			player.setSprinting(false);
		}), "0.200 0.800", "0.050 0.200");
		compare(context, Features.EXHAUSTION, "what 10 blocks of walking, sneaking, sprinting, and swimming cost", () -> exhaust(server, player -> go(player, false),
				player -> {
					player.setPose(Pose.CROUCHING);
					go(player, false);
					player.setPose(Pose.STANDING);
				}, player -> go(player, true), player -> {
					player.setSwimming(true);
					go(player, false);
					player.setSwimming(false);
				}), "0.100 0.100 1.000 0.150", "0.000 0.000 1.000 0.100");
		BlockPos pool = base.west(6);
		fill(server, pool.offset(-1, 0, -1), pool.offset(1, 1, 1), "minecraft:stone");
		for (int depth = 1; depth <= 2; depth++) {
			fill(server, pool, pool.above(), "minecraft:air");
			fill(server, pool, pool.above(depth - 1), "minecraft:water");
			TestSupport.teleport(context, server, Vec3.atBottomCenterOf(pool), 0.0F);
			compare(context, Features.EXHAUSTION, "what 10 blocks cost in water of a depth of " + depth, () -> exhaust(server, player -> go(player, false)), "0.150",
					"0.100");
		}
		fill(server, pool.offset(-1, 0, -1), pool.offset(1, 1, 1), "minecraft:air");
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base), 0.0F);
		context.waitTicks(5);
		compare(context, Features.EXHAUSTION, "what mining stone costs", () -> exhaust(server, player -> Blocks.STONE.playerDestroy(player.level(), player, base.above(5),
				Blocks.STONE.defaultBlockState(), null, new ItemStack(Items.STONE_PICKAXE))), "0.025", "0.005");
		compare(context, Features.EXHAUSTION, "what a cactus, magic, and 10 ticks of Hunger II cost", () -> exhaust(server,
				player -> hurt(player, player.damageSources().cactus()), player -> hurt(player, player.damageSources().magic()), player -> {
					for (int i = 0; i < 10; i++) {
						MobEffects.HUNGER.value().applyEffectTick(player.level(), player, 1);
					}
				}), "0.300 0.000 0.500", "0.100 0.000 0.100");
	}

	/** What the player has on the server after each of the {@code actions}. */
	@SafeVarargs
	private static String exhaust(final TestServerContext server, final Consumer<ServerPlayer>... actions) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			FoodDataAccessor food = (FoodDataAccessor) player.getFoodData();
			String costs = Stream.of(actions).map(action -> {
				food.versionTest$setExhaustion(0.0F);
				action.accept(player);
				return String.format(Locale.ROOT, "%.3f", food.versionTest$getExhaustion());
			}).collect(Collectors.joining(" "));
			food.versionTest$setExhaustion(0.0F);
			player.setDeltaMovement(Vec3.ZERO);
			player.setHealth(player.getMaxHealth());
			return costs;
		});
	}

	private static void go(final ServerPlayer player, final boolean isSprinting) {
		boolean wasOnGround = player.onGround();
		player.setOnGround(true);
		player.setSprinting(isSprinting);
		player.checkMovementStatistics(10.0, 0.0, 0.0);
		player.setSprinting(false);
		player.setOnGround(wasOnGround);
	}

	private static void hurt(final ServerPlayer player, final DamageSource source) {
		player.damageCooldownTime = 0;
		check(player.hurtServer(player.level(), source, 1.0F), "the player should be hurt by " + source);
	}

	private static String trample(final MinecraftServer minecraft, final BlockPos pos) {
		ServerLevel level = minecraft.overworld();
		List<String> results = new ArrayList<>();
		results.add(trample(level, pos, create(level, EntityTypes.CHICKEN, Vec3.atBottomCenterOf(pos.above()))));
		results.add(trample(level, pos, create(level, EntityTypes.PIG, Vec3.atBottomCenterOf(pos.above()))));
		ServerPlayer player = CombatScenarios.player(minecraft);
		player.getAbilities().mayfly = true;
		results.add(trample(level, pos, player));
		player.getAbilities().mayfly = false;
		level.getGameRules().set(GameRules.MOB_GRIEFING, false, minecraft);
		Mob pig = create(level, EntityTypes.PIG, Vec3.atBottomCenterOf(pos.above()));
		results.add(trample(level, pos, pig) + String.format(Locale.ROOT, " %.0f", pig.getMaxHealth() - pig.getHealth()));
		level.getGameRules().set(GameRules.MOB_GRIEFING, true, minecraft);
		return String.join(", ", results);
	}

	/** What a fall of 10 blocks makes of farmland. */
	private static String trample(final ServerLevel level, final BlockPos pos, final LivingEntity entity) {
		BlockState farmland = Blocks.FARMLAND.defaultBlockState();
		level.setBlock(pos, farmland, 2);
		Blocks.FARMLAND.fallOn(level, farmland, pos, entity, 10.0);
		return level.getBlockState(pos).is(Blocks.FARMLAND) ? "farmland" : "dirt";
	}

	private static <T extends Mob> T create(final ServerLevel level, final EntityType<T> type, final Vec3 position) {
		T mob = type.create(level, EntitySpawnReason.COMMAND);
		mob.setPos(position);
		return mob;
	}

	/** Eight blocks of gold and an apple, in a crafting table and in a crafter, which remembers what it has found. */
	private static void checkRecipe(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		for (int round = 0; round < 2; round++) {
			compare(context, Features.NOTCH_APPLE, "what blocks of gold and an apple make in a crafting table, and in a crafter", () -> server.computeOnServer(minecraft -> {
				List<ItemStack> items = new ArrayList<>();
				for (int slot = 0; slot < 9; slot++) {
					items.add(new ItemStack(slot == 4 ? Items.APPLE : Items.GOLD_BLOCK));
				}
				ServerPlayer player = CombatScenarios.player(minecraft);
				CraftingMenu menu = new CraftingMenu(1, player.getInventory(), ContainerLevelAccess.create(player.level(), base));
				for (int slot = 0; slot < 9; slot++) {
					menu.getSlot(slot + 1).set(items.get(slot));
				}
				Optional<ItemStack> crafter = CrafterBlock.getPotentialResults(player.level(), CraftingInput.of(3, 3, items))
						.map(recipe -> recipe.value().assemble(CraftingInput.of(3, 3, items)));
				return menu.getSlot(0).getItem() + ", " + crafter.map(ItemStack::toString).orElse("nothing");
			}), "1 minecraft:enchanted_golden_apple, 1 minecraft:enchanted_golden_apple", "0 minecraft:air, nothing");
		}
	}

	private static void checkSkeletons(final ClientGameTestContext context, final TestServerContext server, final BlockPos arena) {
		server.runCommand("time set midnight");
		compare(context, Features.SKELETON_FIGHT, "how a skeleton fights with someone 9 blocks away", () -> fight(context, server, arena, 9.0),
				"stands, shoots every 40 ticks, weakly", "walks, shoots every 60 ticks, at full power");
		server.runCommand("difficulty hard");
		compare(context, Features.SKELETON_FIGHT, "how a skeleton fights with someone 4 blocks away on hard difficulty",
				() -> fight(context, server, arena, 4.0), "stands, shoots every 20 ticks, weakly", "backs off, shoots every 40 ticks, at full power");
		server.runCommand("difficulty normal");
	}

	/** Lets a skeleton fight with a cow that cannot move. */
	private static String fight(final ClientGameTestContext context, final TestServerContext server, final BlockPos arena, final double distance) {
		server.runOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Cow cow = create(level, EntityTypes.COW, Vec3.atBottomCenterOf(arena));
			cow.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
			cow.setHealth((float) HEALTH);
			cow.setNoAi(true);
			level.addFreshEntity(cow);
			Skeleton skeleton = create(level, EntityTypes.SKELETON, Vec3.atBottomCenterOf(arena).add(distance, 0.0, 0.0));
			skeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
			level.addFreshEntity(skeleton);
			skeleton.setTarget(cow);
			SHOTS.start(skeleton, cow);
		});
		for (int tick = 0; tick < FIGHT_TICKS / 10; tick++) {
			waitForServer(context, server, 10);
			server.runOnServer(minecraft -> SHOTS.follow());
		}
		return server.computeOnServer(minecraft -> {
			double left = SHOTS.skeleton.distanceTo(SHOTS.target);
			LOGGER.info("The skeleton went {} blocks, is {} blocks away, and shot at {} with {}", SHOTS.way, left, SHOTS.ticks, SHOTS.damages);
			SHOTS.skeleton.discard();
			SHOTS.target.discard();
			SHOTS.skeleton = null;
			String move = SHOTS.way < 2.0 ? "stands" : distance < AWAY && left > AWAY ? "backs off" : "walks";
			double damage = SHOTS.damages.stream().mapToDouble(value -> value).average().orElse(0.0);
			check(SHOTS.ticks.size() > 2, "the skeleton should shoot more often than " + SHOTS.ticks.size() + " times");
			// It comes closer until it has seen its target for a while, so the last shots tell.
			int interval = SHOTS.ticks.getLast() - SHOTS.ticks.get(SHOTS.ticks.size() - 2);
			return move + ", shoots every " + Math.round(interval / 10.0F) * 10 + " ticks, " + (damage > FULL_DAMAGE ? "at full power" : "weakly");
		});
	}

	private static String burn(final ClientGameTestContext context, final TestServerContext server, final BlockPos arena) {
		List<Zombie> zombies = server.computeOnServer(minecraft -> Stream.of(false, true).map(isBaby -> {
			ServerLevel level = minecraft.overworld();
			Zombie zombie = create(level, EntityTypes.ZOMBIE, Vec3.atBottomCenterOf(isBaby ? arena.east(3) : arena));
			zombie.setBaby(isBaby);
			zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
			zombie.setHealth((float) HEALTH);
			level.addFreshEntity(zombie);
			return zombie;
		}).toList());
		waitForServer(context, server, SUN_TICKS);
		return server.computeOnServer(minecraft -> zombies.stream().map(zombie -> {
			// The fire may be out again by now, but it has hurt.
			boolean hasBurned = zombie.getHealth() < HEALTH;
			LOGGER.info("The zombie at {} has {} health in {}", zombie.position(), zombie.getHealth(), zombie.level().isRaining() ? "rain" : "the sun");
			zombie.discard();
			return String.valueOf(hasBurned);
		}).collect(Collectors.joining(" ")));
	}

	/** Whether a cactus and a fall hurt soon after a respawn, a cactus later, and the void at once. */
	static String hurtAfterRespawn(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("kill @a");
		context.waitFor(client -> client.player != null && client.player.isDeadOrDying());
		context.runOnClient(client -> client.player.respawn());
		context.waitFor(client -> client.player != null && !client.player.isDeadOrDying() && client.gui.screen() == null);
		waitForServer(context, server, 1);
		int before = server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).tickCount);
		check(before < PROTECTED_TICKS - 10, "the client should be there within " + before + " ticks");
		String early = server.computeOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			check(player.connection.hasClientLoaded(), "the client should have loaded the world");
			return isHurt(player, player.damageSources().cactus()) + " " + isHurt(player, player.damageSources().fall());
		});
		String always = server.computeOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			return String.valueOf(isHurt(player, player.damageSources().fellOutOfWorld()));
		});
		waitForServer(context, server, PROTECTED_TICKS + 10);
		return early + ", " + server.computeOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			return isHurt(player, player.damageSources().cactus());
		}) + ", " + always;
	}

	private static boolean isHurt(final ServerPlayer player, final DamageSource source) {
		player.damageCooldownTime = 0;
		boolean isHurt = player.hurtServer(player.level(), source, 1.0F);
		player.setHealth(player.getMaxHealth());
		return isHurt;
	}

	/** Where a skeleton goes and how it shoots. */
	private static final class Shots {
		private final List<Integer> ticks = new ArrayList<>();
		private final List<Double> damages = new ArrayList<>();
		private Skeleton skeleton;
		private Cow target;
		private Vec3 last;
		private double way;

		private void start(final Skeleton newSkeleton, final Cow newTarget) {
			this.ticks.clear();
			this.damages.clear();
			this.skeleton = newSkeleton;
			this.target = newTarget;
			this.last = null;
			this.way = 0.0;
		}

		private void note(final Arrow arrow) {
			this.ticks.add(this.skeleton.tickCount);
			try {
				Field damage = AbstractArrow.class.getDeclaredField("baseDamage");
				damage.setAccessible(true);
				this.damages.add(damage.getDouble(arrow));
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		}

		private void follow() {
			Vec3 now = this.skeleton.position();
			this.way += this.last == null ? 0.0 : now.distanceTo(this.last);
			this.last = now;
		}
	}
}
