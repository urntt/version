package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.teleport;

import com.urntt.version.gametest.mixin.FirstPersonHandsAndItemsAccessor;
import com.urntt.version.gametest.mixin.FoodDataAccessor;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hits measured on the server, which applies the server rules. The player stands at {@code base}, facing east, with a
 * husk two blocks east of them (husks do not burn in daylight), which has no AI, 1000 health, and none of its natural
 * armor. Every hit runs on the
 * server thread, so the attacker's state (attack strength, sprinting, falling) is set exactly, and the target's
 * health and speed are read right after the hit, before the next tick moves anything.
 */
@SuppressWarnings("UnstableApiUsage")
final class CombatScenarios {
	static final String TARGET = "version_target";
	static final String NEIGHBOR = "version_neighbor";
	static final String ATTACKER = "version_attacker";
	static final String STAND = "version_stand";
	/** An iron sword with Knockback I. */
	static final String KNOCKBACK_SWORD = "minecraft:iron_sword[minecraft:enchantments={\"minecraft:knockback\":1}]";
	private static final float EAST = -90.0F;
	private static final float WEST = 90.0F;
	private static final int HUNGRY_FOOD = 10;
	private static final int PEACEFUL_TICKS = 45;
	private static final float HURT_HEALTH = 10.0F;
	private static final int FULL_FOOD = 20;
	private static final float FULL_SATURATION = 5.0F;
	/** At most this many ticks for a cast bobber to reach the target. */
	private static final int CAST_TICKS = 40;
	/** Ticks that charge any weapon's attack strength fully. */
	private static final int FULL_STRENGTH_TICKS = 30;

	private CombatScenarios() {
	}

	/** Puts the player at {@code base} facing east with an iron sword, and the target husk two blocks east. */
	static void setUp(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		setUpPlayer(context, server, base);
		summonHusk(server, base.east(2), TARGET);
	}

	/** Puts the player at {@code base} facing east with an iron sword. */
	static void setUpPlayer(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		holdItem(context, server, "minecraft:iron_sword");
	}

	/**
	 * Puts {@code item} in the player's main hand, and waits until the player's attributes include it. The hand is emptied
	 * first, because putting the same item back changes nothing, so its modifiers would stay as they were.
	 */
	static void holdItem(final ClientGameTestContext context, final TestServerContext server, final String item) {
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
		context.waitTicks(2);
		server.runCommand("item replace entity @p weapon.mainhand with " + item);
		context.waitTicks(2);
	}

	/** Puts iron armor on the player, each piece with {@code enchantments} (a component value, or empty). */
	static void wearIronArmor(final ClientGameTestContext context, final TestServerContext server, final String enchantments) {
		String components = enchantments.isEmpty() ? "" : "[minecraft:enchantments=" + enchantments + "]";
		for (String piece : new String[] {"head:iron_helmet", "chest:iron_chestplate", "legs:iron_leggings", "feet:iron_boots"}) {
			String[] parts = piece.split(":");
			server.runCommand("item replace entity @p armor." + parts[0] + " with minecraft:" + parts[1] + components);
		}
		context.waitTicks(2);
	}

	static void takeOffArmor(final ClientGameTestContext context, final TestServerContext server) {
		for (String slot : new String[] {"head", "chest", "legs", "feet"}) {
			server.runCommand("item replace entity @p armor." + slot + " with minecraft:air");
		}
		context.waitTicks(2);
	}

	/**
	 * Hurts the player by {@code damage} with a mob attack that has no attacker, which armor and enchantments reduce and
	 * the difficulty does not scale.
	 *
	 * @return the health the player lost
	 */
	static float hurtPlayer(final TestServerContext server, final float damage) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			player.damageCooldownTime = 0;
			float health = player.getHealth();
			player.hurtServer(player.level(), player.damageSources().source(DamageTypes.MOB_ATTACK), damage);
			float lost = health - player.getHealth();
			player.setHealth(player.getMaxHealth());
			return lost;
		});
	}

	static void summonHusk(final TestServerContext server, final BlockPos pos, final String tag) {
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:husk %.1f %d %.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,"
				+ "Tags:[\"%s\"],attributes:[{id:\"minecraft:max_health\",base:1000.0},{id:\"minecraft:armor\",base:0.0}],"
				+ "Health:1000.0f}", pos.getX() + 0.5,
				pos.getY(), pos.getZ() + 0.5, tag));
	}

	/** Removes the husks with {@code tag} at once, without the dying husk that killing it leaves for a second. */
	static void remove(final TestServerContext server, final String tag) {
		server.runOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			player.level().getEntitiesOfClass(Husk.class, new AABB(player.blockPosition()).inflate(16.0),
					husk -> husk.entityTags().contains(tag)).forEach(Entity::discard);
		});
	}

	/**
	 * Waits until the attack strength is full, then hits the target once with {@code before} applied to the attacker
	 * first, and undoes the attacker's state afterwards.
	 */
	static Hit hit(final ClientGameTestContext context, final TestServerContext server, final Consumer<ServerPlayer> before) {
		context.waitTicks(FULL_STRENGTH_TICKS);
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			Husk target = husk(minecraft, TARGET);
			// Let the hit count in full, as after the damage cooldown.
				target.damageCooldownTime = 0;
			// Mobs without AI do not fall, so the target only stands on the ground because it is set to.
			target.setOnGround(true);
			float health = target.getHealth();
			float exhaustion = ((FoodDataAccessor) player.getFoodData()).versionTest$getExhaustion();
			before.accept(player);
			player.attack(target);
			Hit hit = new Hit(health - target.getHealth(), target.getDeltaMovement(),
					((FoodDataAccessor) player.getFoodData()).versionTest$getExhaustion() - exhaustion);
			player.setSprinting(false);
			player.resetFallDistance();
			player.setOnGround(true);
			target.setDeltaMovement(Vec3.ZERO);
			target.setHealth(target.getMaxHealth());
			return hit;
		});
	}

	/** A full-strength hit from a player standing still. */
	static Hit plainHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> {
		});
	}

	/** A hit right after the attack strength was reset, as when hitting twice in quick succession. */
	static Hit quickHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, ServerPlayer::resetAttackStrengthTicker);
	}

	/** A falling hit right after the attack strength was reset: critical only if the strength counts as full. */
	static Hit quickFallingHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> {
			player.resetAttackStrengthTicker();
			player.fallDistance = 1.0;
			player.setOnGround(false);
		});
	}

	/**
	 * A husk west of the target, facing east and holding {@code item}, hits the target.
	 *
	 * @return the target's speed right after the hit
	 */
	static Vec3 mobHit(final ClientGameTestContext context, final TestServerContext server, final BlockPos base, final String item) {
		BlockPos pos = base.east();
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:husk %.1f %d %.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,"
				+ "Rotation:[-90.0f,0.0f],Tags:[\"%s\"]}", pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, ATTACKER));
		server.runCommand("item replace entity @e[tag=" + ATTACKER + ",limit=1] weapon.mainhand with " + item);
		context.waitTicks(2);
		try {
			return server.computeOnServer(minecraft -> {
				Husk target = husk(minecraft, TARGET);
				// Let the hit count in full, as after the damage cooldown.
				target.damageCooldownTime = 0;
				target.setOnGround(true);
				husk(minecraft, ATTACKER).doHurtTarget(player(minecraft).level(), target);
				Vec3 speed = target.getDeltaMovement();
				target.setDeltaMovement(Vec3.ZERO);
				target.setHealth(target.getMaxHealth());
				return speed;
			});
		} finally {
			remove(server, ATTACKER);
		}
	}

	/** A sprinting hit right after the attack strength was reset. */
	static Hit quickSprintingHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> {
			player.resetAttackStrengthTicker();
			player.setSprinting(true);
		});
	}

	/** A full-strength hit while sprinting and falling. */
	static Hit sprintingFallingHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> {
			player.setSprinting(true);
			player.fallDistance = 1.0;
			player.setOnGround(false);
		});
	}

	/** A full-strength hit while sprinting, on the ground. */
	static Hit sprintingHit(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> player.setSprinting(true));
	}

	/** A full-strength hit on a target in the air, falling at 0.5 blocks per tick. */
	static Hit hitInTheAir(final ClientGameTestContext context, final TestServerContext server) {
		return hit(context, server, player -> {
			Husk target = husk(player.level().getServer(), TARGET);
			target.setDeltaMovement(0.0, -0.5, 0.0);
			target.setOnGround(false);
		});
	}

	/**
	 * A full-strength sword hit with a second husk right next to the target.
	 *
	 * @return the damage the second husk took
	 */
	static float sweptNeighborDamage(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		summonHusk(server, base.east(2).south(), NEIGHBOR);
		context.waitTicks(2);
		try {
			float before = server.computeOnServer(minecraft -> husk(minecraft, NEIGHBOR).getHealth());
			plainHit(context, server);
			return before - server.computeOnServer(minecraft -> husk(minecraft, NEIGHBOR).getHealth());
		} finally {
			remove(server, NEIGHBOR);
		}
	}

	/** Gives the target {@code resistance} knockback resistance, hits it {@code count} times, and lists the pushes. */
	static List<Double> pushesWithResistance(final ClientGameTestContext context, final TestServerContext server,
			final double resistance, final int count) {
		server.runCommand(String.format(Locale.ROOT, "attribute @e[tag=%s,limit=1] minecraft:knockback_resistance base set %.2f",
				TARGET, resistance));
		try {
			List<Double> pushes = new java.util.ArrayList<>();
			for (int i = 0; i < count; i++) {
				pushes.add(plainHit(context, server).speed().horizontalDistance());
			}
			return pushes;
		} finally {
			server.runCommand(String.format(Locale.ROOT, "attribute @e[tag=%s,limit=1] minecraft:knockback_resistance base reset", TARGET));
		}
	}

	/**
	 * Sets the player to 10 health with {@code food} food, {@code saturation} saturation and no exhaustion, waits
	 * {@code ticks}, and then reads what natural regeneration did. The player is back to full health and food afterwards.
	 */
	static Food regenerate(final ClientGameTestContext context, final TestServerContext server, final int food,
			final float saturation, final int ticks) {
		server.runOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			player.setHealth(HURT_HEALTH);
			player.getFoodData().setFoodLevel(food);
			player.getFoodData().setSaturation(saturation);
			((FoodDataAccessor) player.getFoodData()).versionTest$setExhaustion(0.0F);
		});
		context.waitTicks(ticks);
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			Food result = new Food(player.getHealth() - HURT_HEALTH, player.getFoodData().getFoodLevel(),
					((FoodDataAccessor) player.getFoodData()).versionTest$getExhaustion());
			player.setHealth(player.getMaxHealth());
			player.getFoodData().setFoodLevel(FULL_FOOD);
			player.getFoodData().setSaturation(FULL_SATURATION);
			return result;
		});
	}

	/**
	 * Sets the player to 10 health, 10 food, and no saturation in a peaceful world, waits 45 ticks, and then reads what the
	 * difficulty did. The player is back to full health and food, and the world to normal difficulty, afterwards.
	 */
	static PeacefulFood peaceful(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("difficulty peaceful");
		server.runOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			player.setHealth(HURT_HEALTH);
			player.getFoodData().setFoodLevel(HUNGRY_FOOD);
			player.getFoodData().setSaturation(0.0F);
		});
		context.waitTicks(PEACEFUL_TICKS);
		PeacefulFood result = server.computeOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			PeacefulFood food = new PeacefulFood(player.getHealth() - HURT_HEALTH, player.getFoodData().getFoodLevel() - HUNGRY_FOOD,
					player.getFoodData().getSaturationLevel());
			player.setHealth(player.getMaxHealth());
			player.getFoodData().setFoodLevel(FULL_FOOD);
			player.getFoodData().setSaturation(FULL_SATURATION);
			return food;
		});
		server.runCommand("difficulty normal");
		return result;
	}

	/** What peaceful difficulty gave the player: health, food, and saturation. */
	record PeacefulFood(float healed, int food, float saturation) {
	}

	/**
	 * An arrow, or a trident, in water at {@code water}, which starts at a speed of 0.1 without gravity.
	 *
	 * @return the share of its speed it keeps in a tick
	 */
	static double keptInWater(final Level level, final BlockPos water, final EntityType<? extends AbstractArrow> type) {
		AbstractArrow arrow = type.create(level, EntitySpawnReason.COMMAND);
		arrow.setPos(Vec3.atCenterOf(water));
		arrow.setNoGravity(true);
		arrow.setDeltaMovement(0.1, 0.0, 0.0);
		// The first tick finds out that the arrow is in water.
		arrow.tick();
		double before = arrow.getDeltaMovement().x;
		arrow.tick();
		return arrow.getDeltaMovement().x / before;
	}

	/** The player eats an enchanted golden apple, without any effect before; the effects are cleared afterwards. */
	static Effects eatEnchantedApple(final TestServerContext server) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = player(minecraft);
			player.removeAllEffects();
			new ItemStack(Items.ENCHANTED_GOLDEN_APPLE).finishUsingItem(player.level(), player);
			Effects effects = new Effects(effect(player, MobEffects.REGENERATION), effect(player, MobEffects.ABSORPTION),
					effect(player, MobEffects.RESISTANCE), effect(player, MobEffects.FIRE_RESISTANCE));
			player.removeAllEffects();
			player.setAbsorptionAmount(0.0F);
			return effects;
		});
	}

	/**
	 * The player, facing away from the target with an iron sword, holds the use key, and takes 10 damage meanwhile.
	 *
	 * @return whether the server saw the player using the sword, and the health the player lost
	 */
	static Block holdSwordUp(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), WEST);
		context.getInput().holdKey(options -> options.keyUse);
		try {
			context.waitTicks(5);
			boolean using = server.computeOnServer(minecraft -> {
				ServerPlayer player = player(minecraft);
				return player.isUsingItem() && player.getUseItem().is(Items.IRON_SWORD);
			});
			int remaining = server.computeOnServer(minecraft -> player(minecraft).getUseItemRemainingTicks());
			ItemUseAnimation animation = context.computeOnClient(client -> client.player.getMainHandItem().getUseAnimation());
			return new Block(using, remaining, animation, hurtPlayer(server, 10.0F));
		} finally {
			context.getInput().releaseKey(options -> options.keyUse);
			context.waitTicks(5);
			teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		}
	}

	/**
	 * The player, facing the target with a fishing rod, casts it, and the bobber flies into the target.
	 *
	 * @return whether the bobber hooked the target, and the target's hurt time and speed right then
	 */
	static Rod castAtTarget(final ClientGameTestContext context, final TestServerContext server) {
		holdItem(context, server, "minecraft:fishing_rod");
		// Let the hurt time of earlier hits run out.
		context.waitTicks(FULL_STRENGTH_TICKS);
		try {
			context.getInput().pressKey(options -> options.keyUse);
			for (int tick = 0; tick < CAST_TICKS; tick++) {
				context.waitTick();
				Rod rod = server.computeOnServer(minecraft -> {
					ServerPlayer player = player(minecraft);
					Husk target = husk(minecraft, TARGET);
					boolean hooked = player.fishing != null && player.fishing.getHookedIn() == target;
					return new Rod(hooked, target.hurtTime, target.getDeltaMovement());
				});
				if (rod.hooked()) {
					return rod;
				}
			}
			return new Rod(false, 0, Vec3.ZERO);
		} finally {
			server.runCommand("kill @e[type=minecraft:fishing_bobber]");
			server.runOnServer(minecraft -> husk(minecraft, TARGET).setDeltaMovement(Vec3.ZERO));
			holdItem(context, server, "minecraft:iron_sword");
		}
	}

	/**
	 * An armor stand {@code distance} blocks east of the player, measured to its center, and {@code side} blocks to the
	 * south: the client picks along the player's view to the east.
	 *
	 * @return what the client picks
	 */
	static HitResult.Type pickStand(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final double distance, final double side) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:armor_stand %.3f %d %.3f {NoGravity:1b,Invulnerable:1b,Tags:[\"%s\"]}",
				spot.getX() + 0.5 + distance, spot.getY(), spot.getZ() + 0.5 + side, STAND));
		try {
			context.waitFor(client -> !client.level.getEntitiesOfClass(ArmorStand.class, new AABB(spot).inflate(8.0)).isEmpty());
			return context.computeOnClient(client -> client.player.raycastHitResult(1.0F, client.player).getType());
		} finally {
			server.runOnServer(minecraft -> player(minecraft).level().getEntitiesOfClass(ArmorStand.class,
					new AABB(spot).inflate(8.0), stand -> stand.entityTags().contains(STAND)).forEach(Entity::discard));
			context.waitTicks(2);
		}
	}

	/**
	 * The client swings: its attack strength starts over.
	 *
	 * @return how high the first-person main hand is two ticks later
	 */
	static float handHeightAfterSwing(final ClientGameTestContext context) {
		context.waitTicks(FULL_STRENGTH_TICKS);
		context.runOnClient(client -> client.player.resetAttackStrengthTicker());
		context.waitTicks(2);
		float height = context.computeOnClient(CombatScenarios::mainHandHeight);
		context.waitTicks(FULL_STRENGTH_TICKS);
		return height;
	}

	/** How high the first-person main hand is, from 0 to 1. */
	static float mainHandHeight(final Minecraft client) {
		return ((FirstPersonHandsAndItemsAccessor) client.player.firstPersonHandsAndItems()).versionTest$getMainHandHeight();
	}

	private static Effect effect(final ServerPlayer player, final net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> effect) {
		MobEffectInstance instance = player.getEffect(effect);
		return instance == null ? new Effect(-1, 0) : new Effect(instance.getAmplifier(), instance.getDuration());
	}

	/** Health gained, and the food level and exhaustion afterwards. */
	record Food(float healed, int food, float exhaustion) {
	}

	/** An effect's amplifier (-1 without the effect) and duration in ticks. */
	record Effect(int amplifier, int duration) {
	}

	record Effects(Effect regeneration, Effect absorption, Effect resistance, Effect fireResistance) {
	}

	/**
	 * Whether the server saw the sword in use, for how many more ticks it could be held up, the use animation the client
	 * draws, and the health the player lost.
	 */
	record Block(boolean using, int remainingTicks, ItemUseAnimation animation, float damage) {
	}

	record Rod(boolean hooked, int targetHurtTime, Vec3 targetSpeed) {
	}

	/** The damage a hit dealt, the target's speed right after it, and the exhaustion it cost the attacker. */
	record Hit(float damage, Vec3 speed, float exhaustion) {
	}

	static ServerPlayer player(final MinecraftServer minecraft) {
		return minecraft.getPlayerList().getPlayers().getFirst();
	}

	static Husk husk(final MinecraftServer minecraft, final String tag) {
		ServerPlayer player = player(minecraft);
		return player.level().getEntitiesOfClass(Husk.class, new AABB(player.blockPosition()).inflate(16.0),
				husk -> husk.isAlive() && husk.entityTags().contains(tag)).getFirst();
	}
}
