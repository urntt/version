package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the features about projectiles, potions, and fishing on the integrated server, each in both of its versions: how
 * far projectiles miss and what they take over from the one who shoots them, whom splash potions reach and for how long,
 * the times of Poison and Regeneration, and where there is treasure.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionProjectilesGameTest implements FabricClientGameTest {
	private static final int SHOTS = 20000;
	private static final int CATCHES = 4000;
	/** The most that a projectile misses along one axis now with an inaccuracy of 1. */
	private static final double MOST = 0.0172275;
	/** What 20000 shots come close to at least once. */
	private static final double NEARLY_MOST = 0.016;
	private static final int LAKE_REACH = 4;
	private static final List<Holder<Potion>> CHANGED = List.of(Potions.POISON, Potions.STRONG_POISON, Potions.LONG_POISON,
			Potions.REGENERATION, Potions.STRONG_REGENERATION, Potions.LONG_REGENERATION);

	/** The snowball that appeared last. */
	private static volatile Vec3 thrown;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
			if (entity instanceof Snowball) {
				thrown = entity.getDeltaMovement();
			}
		});
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			server.runCommand("gamerule spawn_mobs false");
			BlockPos base = TestSupport.feet(context);

			compare(context, Features.PROJECTILE_SPREAD, "how far arrows and snowballs miss at most, and on average",
					() -> server.computeOnServer(minecraft -> misses(new Arrow(EntityTypes.ARROW, minecraft.overworld())) + ", "
							+ misses(new Snowball(EntityTypes.SNOWBALL, minecraft.overworld()))), "far 0.006, far 0.006", "limited 0.006, limited 0.006");
			compare(context, Features.SHOOTER_MOTION, "the speed of an arrow and a snowball from someone who moves by 6 and up by 3, off the ground and on it",
					() -> server.computeOnServer(minecraft -> shooterMotion(minecraft, false) + "; " + shooterMotion(minecraft, true)),
					"0 0, 0 0; 0 0, 0 0", "6 3, 6 3; 6 0, 6 0");
			compare(context, Features.SHOOTER_MOTION, "the sideways speed of a snowball that a player throws while walking to the left",
					() -> throwWalking(context, server, base), "0.0", "0.2");
			checkSplash(context, server, base.east(10));
			checkTimes(context, server);
			checkOpenWater(context, server, base.south(14));
		}
		TestSupport.resetConfig(context);
	}

	private static String misses(final Projectile projectile) {
		double most = 0.0;
		double sum = 0.0;
		for (int i = 0; i < SHOTS; i++) {
			projectile.shoot(1.0, 0.0, 0.0, 1.0F, 1.0F);
			double miss = Math.abs(projectile.getDeltaMovement().y);
			most = Math.max(most, miss);
			sum += miss;
		}
		LOGGER.info("{} misses by at most {}, and by {} on average", projectile, most, sum / SHOTS);
		String limit = most > MOST + 1.0E-6 ? "far" : most > NEARLY_MOST ? "limited" : "less";
		return limit + String.format(Locale.ROOT, " %.3f", sum / SHOTS);
	}

	private static String shooterMotion(final MinecraftServer minecraft, final boolean isOnGround) {
		ServerPlayer player = CombatScenarios.player(minecraft);
		boolean wasOnGround = player.onGround();
		player.setOnGround(isOnGround);
		player.setKnownMovement(new Vec3(6.0, 3.0, 0.0));
		String result = Stream.of(new Arrow(EntityTypes.ARROW, player.level()), new Snowball(EntityTypes.SNOWBALL, player.level())).map(projectile -> {
			// Towards the south, so that the shot itself gives no speed to the east.
			projectile.shootFromRotation(player, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
			return Math.round(projectile.getDeltaMovement().x) + " " + Math.round(projectile.getDeltaMovement().y);
		}).collect(Collectors.joining(", "));
		player.setKnownMovement(Vec3.ZERO);
		player.setOnGround(wasOnGround);
		return result;
	}

	/** With the real keys, whose packets the server gets in the order that the client sends them in. */
	private static String throwWalking(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base), 0.0F);
		CombatScenarios.holdItem(context, server, "minecraft:snowball 16");
		thrown = null;
		context.getInput().holdKey(options -> options.keyLeft);
		context.waitTicks(10);
		context.getInput().holdKeyFor(options -> options.keyUse, 2);
		context.waitTicks(2);
		context.getInput().releaseKey(options -> options.keyLeft);
		waitForServer(context, server, 5);
		CombatScenarios.holdItem(context, server, "minecraft:air");
		check(thrown != null, "the player should throw a snowball");
		LOGGER.info("The snowball flies by {}", thrown);
		return String.format(Locale.ROOT, "%.1f", Math.abs(thrown.x));
	}

	private static void checkSplash(final ClientGameTestContext context, final TestServerContext server, final BlockPos place) {
		compare(context, Features.SPLASH_POTIONS, "for how many ticks a bottle that breaks on the ground works about 1, 2, 3.5, and 4.4 blocks away, and 1.5 above",
				() -> server.computeOnServer(minecraft -> {
					ServerLevel level = minecraft.overworld();
					Vec3 center = Vec3.atBottomCenterOf(place);
					List<Pig> pigs = Stream.of(new Vec3(1.005, 0.0, 0.0), new Vec3(2.005, 0.0, 0.0), new Vec3(3.505, 0.0, 0.0), new Vec3(4.405, 0.0, 0.0),
							new Vec3(0.0, 1.51, 0.0)).map(offset -> pig(level, center.add(offset))).toList();
					throwBottle(level, center.add(0.0, 1.0, 0.0), new Vec3(0.0, -2.0, 0.0));
					return durations(pigs);
				}), "1744 1188 240 - 2357", "3393 2493 1143 333 2646");
		compare(context, Features.SPLASH_POTIONS, "for how many ticks a bottle that hits a pig works on it, and on another one behind it",
				() -> server.computeOnServer(minecraft -> {
					ServerLevel level = minecraft.overworld();
					Vec3 center = Vec3.atBottomCenterOf(place);
					List<Pig> pigs = List.of(pig(level, center.add(1.0, 0.0, 0.0)), pig(level, center.add(2.505, 0.0, 0.0)));
					throwBottle(level, center.add(-1.0, 0.4, 0.0), new Vec3(2.0, 0.0, 0.0));
					return durations(pigs);
				}), "2701 319", "3600 2358");
	}

	private static Pig pig(final ServerLevel level, final Vec3 position) {
		Pig pig = EntityTypes.PIG.create(level, EntitySpawnReason.COMMAND);
		pig.setPos(position);
		pig.setNoAi(true);
		level.addFreshEntity(pig);
		return pig;
	}

	/** Lets a bottle of Swiftness, which has flown for six ticks, break in its next one. */
	private static void throwBottle(final ServerLevel level, final Vec3 from, final Vec3 speed) {
		ThrownSplashPotion potion = new ThrownSplashPotion(level, from.x, from.y, from.z, PotionContents.createItemStack(Items.SPLASH_POTION, Potions.SWIFTNESS));
		potion.tickCount = 6;
		potion.setDeltaMovement(speed);
		// As the level does before each tick.
		potion.setOldPosAndRot();
		potion.tick();
		check(potion.isRemoved(), "the bottle should break");
	}

	private static String durations(final List<Pig> pigs) {
		return pigs.stream().map(pig -> {
			MobEffectInstance effect = pig.getEffect(MobEffects.SPEED);
			pig.discard();
			return effect == null ? "-" : String.valueOf(effect.getDuration());
		}).collect(Collectors.joining(" "));
	}

	private static void checkTimes(final ClientGameTestContext context, final TestServerContext server) {
		compare(context, Features.POTION_TIMES, "how long Poison and Regeneration last on the server", () -> server.computeOnServer(minecraft -> times()),
				"900 450 2400 900 450 2400", "900 432 1800 900 450 1800");
		compare(context, Features.POTION_TIMES, "how long Poison and Regeneration last on the client", () -> context.computeOnClient(client -> times()),
				"900 450 2400 900 450 2400", "900 432 1800 900 450 1800");
		compare(context, Features.POTION_TIMES, "what the tooltips of long Poison tell", () -> tooltips(context), "02:00 02:00", "01:30 01:30");
		compare(context, Features.SPLASH_POTIONS, "what the tooltips of long Poison tell, to drink and to throw", () -> tooltips(context), "01:30 01:07", "01:30 01:30");

		TreeMap<String, String> current = context.computeOnClient(client -> allTimes());
		setVersion(context, Features.POTION_TIMES, GameVersion.V1_8_9);
		TreeMap<String, String> older = context.computeOnClient(client -> allTimes());
		setVersion(context, Features.POTION_TIMES, GameVersion.CURRENT);
		TreeSet<String> changed = current.keySet().stream().filter(name -> !current.get(name).equals(older.get(name))).collect(Collectors.toCollection(TreeSet::new));
		LOGGER.info("Of {} potions, these change: {}", current.size(), changed);
		check(changed.toString().equals("[minecraft:long_poison, minecraft:long_regeneration, minecraft:strong_poison]"),
				"only strong Poison and long Poison and Regeneration should change, but " + changed + " do");
	}

	private static String times() {
		return CHANGED.stream().map(potion -> {
			List<MobEffectInstance> effects = potion.value().getEffects();
			boolean isStrong = potion == Potions.STRONG_POISON || potion == Potions.STRONG_REGENERATION;
			check(effects.size() == 1 && effects.getFirst().getAmplifier() == (isStrong ? 1 : 0), "the level should stay");
			return String.valueOf(effects.getFirst().getDuration());
		}).collect(Collectors.joining(" "));
	}

	private static TreeMap<String, String> allTimes() {
		TreeMap<String, String> times = new TreeMap<>();
		BuiltInRegistries.POTION.listElements().forEach(potion -> times.put(potion.key().identifier().toString(), String.valueOf(potion.value().getEffects())));
		return times;
	}

	private static String tooltips(final ClientGameTestContext context) {
		return context.computeOnClient(client -> Stream.of(Items.POTION, Items.SPLASH_POTION).map(item -> {
			ItemStack stack = PotionContents.createItemStack(item, Potions.LONG_POISON);
			String line = stack.getTooltipLines(Item.TooltipContext.of(client.level), client.player, TooltipFlag.NORMAL).get(1).getString();
			return line.replaceAll(".*\\((.*)\\).*", "$1");
		}).collect(Collectors.joining(" ")));
	}

	private static void checkOpenWater(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos surface = base.below();
		BlockPos from = surface.offset(-LAKE_REACH, -1, -LAKE_REACH);
		BlockPos to = surface.offset(LAKE_REACH, 0, LAKE_REACH);
		fill(server, from.below(), to.below(2), "minecraft:stone");
		fill(server, from, to, "minecraft:water");
		// Close enough to keep the line, and out of the water.
		TestSupport.teleport(context, server, Vec3.atBottomCenterOf(base.north(LAKE_REACH + 2)), 0.0F);
		compare(context, Features.OPEN_WATER, "whether there is treasure in a lake", () -> treasure(context, server, surface), "true", "true");
		fill(server, from, to, "minecraft:stone");
		fill(server, surface.below(), surface, "minecraft:water");
		compare(context, Features.OPEN_WATER, "whether there is treasure in a hole", () -> treasure(context, server, surface), "true", "false");
	}

	/** Lets a bobber fall into the water and a fish come, and then looks what is on the hook. */
	private static String treasure(final ClientGameTestContext context, final TestServerContext server, final BlockPos surface) {
		CombatScenarios.holdItem(context, server, "minecraft:fishing_rod");
		server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			FishingHook hook = new FishingHook(player, player.level(), 0, 0);
			hook.setPos(Vec3.atCenterOf(surface).add(0.0, 1.0, 0.0));
			hook.setDeltaMovement(Vec3.ZERO);
			player.level().addFreshEntity(hook);
		});
		waitForServer(context, server, 40);
		server.runOnServer(minecraft -> set(hook(minecraft), "timeUntilHooked", 80));
		waitForServer(context, server, 40);
		String result = server.computeOnServer(minecraft -> {
			FishingHook hook = hook(minecraft);
			// It goes up and down, so it is out of the water at times.
			double depth = Vec3.atBottomCenterOf(surface).y + 1.0 - hook.getY();
			check(depth > -0.3 && depth < 0.7 && hook.getBlockX() == surface.getX() && hook.getBlockZ() == surface.getZ(),
					"the bobber should float in the water, but is " + depth + " blocks deep at " + hook.position());
			LootParams params = new LootParams.Builder(minecraft.overworld()).withParameter(LootContextParams.ORIGIN, hook.position())
					.withParameter(LootContextParams.TOOL, new ItemStack(Items.FISHING_ROD)).withParameter(LootContextParams.THIS_ENTITY, hook)
					.create(LootContextParamSets.FISHING);
			LootTable table = minecraft.reloadableRegistries().getLootTable(BuiltInLootTables.FISHING);
			int treasure = 0;
			for (int i = 0; i < CATCHES; i++) {
				treasure += table.getRandomItems(params).stream().anyMatch(item -> item.is(Items.SADDLE) || item.is(Items.NAME_TAG) || item.is(Items.ENCHANTED_BOOK))
						? 1 : 0;
			}
			LOGGER.info("{} of {} catches are a saddle, a name tag, or a book", treasure, CATCHES);
			hook.discard();
			return String.valueOf(treasure > 0);
		});
		CombatScenarios.holdItem(context, server, "minecraft:air");
		return result;
	}

	private static FishingHook hook(final MinecraftServer minecraft) {
		FishingHook hook = CombatScenarios.player(minecraft).fishing;
		check(hook != null, "the bobber should be there");
		return hook;
	}

	private static void set(final Entity entity, final String name, final int value) {
		try {
			Field field = entity.getClass().getDeclaredField(name);
			field.setAccessible(true);
			field.setInt(entity, value);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}
}
