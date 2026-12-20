package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Measures the combat and survival rules in a singleplayer world, each in both of its versions. The integrated server
 * follows the host, so the hits measured on it apply the version set on the client.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionCombatGameTest implements FabricClientGameTest {
	/** How far a measured value may be from the expected one. */
	private static final double TOLERANCE = 1.0E-4;
	/** An iron sword's damage: the player's 1 plus the sword's 5. */
	private static final float IRON_SWORD = 6.0F;
	/** Knockback strength of being hit, and the extra knockback of a sprinting hit or Knockback I. */
	private static final double PUSH = 0.4;
	private static final double SPRINT_PUSH_1_8_9 = 0.5;
	private static final int RESISTANCE_HITS = 8;
	private static final int PROTECTION_HITS = 12;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			// Peaceful heals on its own, which would hide natural regeneration.
			server.runCommand("difficulty normal");
			BlockPos base = TestSupport.feet(context);
			CombatScenarios.setUp(context, server, base);

			checkAttackCooldown(context, server);
			checkSweep(context, server, base);
			checkCrits(context, server);
			checkKnockback(context, server, base);
			checkAttackExhaustion(context, server);
			checkWeapons(context, server);
			checkSharpness(context, server);
			checkStrength(context, server);
			checkArmor(context, server);
			checkProtection(context, server);
			checkRegeneration(context, server);
			checkEnchantedApple(context, server);
			checkSwordBlock(context, server, base);
			checkRodHit(context, server);
			checkTargetMargin(context, server, base);
			checkCreativeReach(context, server, base);
			checkHandDip(context);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkAttackCooldown(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Hit current = CombatScenarios.quickHit(context, server);
		LOGGER.info("A quick hit with the current attack cooldown: {}", current);
		check(current.damage() < 2.0F, "with the current cooldown a quick hit should be weak, but " + current);

		CombatScenarios.Hit falling = CombatScenarios.quickFallingHit(context, server);
		LOGGER.info("A quick falling hit with the current attack cooldown: {}", falling);
		check(falling.damage() < 2.0F, "with the current cooldown a quick falling hit should be weak and not critical, but " + falling);

		setVersion(context, Features.ATTACK_COOLDOWN, GameVersion.V1_8_9);
		CombatScenarios.Hit old = CombatScenarios.quickHit(context, server);
		LOGGER.info("A quick hit with 1.8.9's attack cooldown: {}", old);
		checkDamage(old, IRON_SWORD, "a quick hit with 1.8.9's cooldown");
		CombatScenarios.Hit oldFalling = CombatScenarios.quickFallingHit(context, server);
		LOGGER.info("A quick falling hit with 1.8.9's attack cooldown: {}", oldFalling);
		checkDamage(oldFalling, IRON_SWORD * 1.5F, "a quick falling hit with 1.8.9's cooldown (critical, as strength counts as full)");
		setVersion(context, Features.ATTACK_COOLDOWN, GameVersion.CURRENT);
	}

	private static void checkSweep(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		float current = CombatScenarios.sweptNeighborDamage(context, server, base);
		LOGGER.info("Damage to the husk next to the target with the current sweeping: {}", current);
		check(Math.abs(current - 1.0F) < TOLERANCE, "with the current sweeping the neighbor should take 1, but took " + current);

		setVersion(context, Features.SWEEP, GameVersion.V1_8_9);
		float old = CombatScenarios.sweptNeighborDamage(context, server, base);
		LOGGER.info("Damage to the husk next to the target with 1.8.9's sweeping: {}", old);
		check(old == 0.0F, "with 1.8.9's rules the neighbor should take nothing, but took " + old);
		setVersion(context, Features.SWEEP, GameVersion.CURRENT);
	}

	private static void checkCrits(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Hit current = CombatScenarios.sprintingFallingHit(context, server);
		LOGGER.info("A sprinting falling hit with the current critical hits: {}", current);
		checkDamage(current, IRON_SWORD, "a sprinting falling hit with the current critical hits (not critical)");

		setVersion(context, Features.CRITS, GameVersion.V1_8_9);
		CombatScenarios.Hit old = CombatScenarios.sprintingFallingHit(context, server);
		LOGGER.info("A sprinting falling hit with 1.8.9's critical hits: {}", old);
		checkDamage(old, IRON_SWORD * 1.5F, "a sprinting falling hit with 1.8.9's critical hits (critical)");
		setVersion(context, Features.CRITS, GameVersion.CURRENT);
	}

	private static void checkKnockback(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CombatScenarios.Hit air = CombatScenarios.hitInTheAir(context, server);
		CombatScenarios.Hit sprint = CombatScenarios.sprintingHit(context, server);
		Vec3 enchanted = knockbackSwordHit(context, server);
		Vec3 mob = CombatScenarios.mobHit(context, server, base, CombatScenarios.KNOCKBACK_SWORD);
		CombatScenarios.Hit quickSprint = CombatScenarios.quickSprintingHit(context, server);
		List<Double> resisted = CombatScenarios.pushesWithResistance(context, server, 0.5, RESISTANCE_HITS);
		LOGGER.info("Knockback with the current rules: in the air {}, sprinting {}, Knockback I {}, a husk's Knockback I {}, "
				+ "a quick sprinting hit {}, with resistance 0.5 {}", air.speed(), sprint.speed(), enchanted, mob, quickSprint.speed(), resisted);
		checkSpeed(air.speed(), new Vec3(PUSH, -0.5, 0.0), "a target falling at 0.5 with the current knockback");
		checkSpeed(sprint.speed(), new Vec3(PUSH / 2.0 + 0.5, PUSH, 0.0), "a sprinting hit with the current knockback");
		checkSpeed(enchanted, new Vec3(PUSH / 2.0 + 0.5, PUSH, 0.0), "a Knockback I hit with the current knockback");
		checkSpeed(mob, new Vec3(PUSH / 2.0 + 0.5, PUSH, 0.0), "a husk's Knockback I hit with the current knockback");
		checkSpeed(quickSprint.speed(), new Vec3(PUSH, PUSH, 0.0), "a quick sprinting hit with the current knockback (no extra push)");
		check(resisted.stream().allMatch(push -> Math.abs(push - PUSH / 2.0) < TOLERANCE),
				"with the current knockback, resistance 0.5 should halve every push, but they were " + resisted);

		setVersion(context, Features.KNOCKBACK, GameVersion.V1_8_9);
		CombatScenarios.Hit oldAir = CombatScenarios.hitInTheAir(context, server);
		CombatScenarios.Hit oldSprint = CombatScenarios.sprintingHit(context, server);
		Vec3 oldEnchanted = knockbackSwordHit(context, server);
		Vec3 oldMob = CombatScenarios.mobHit(context, server, base, CombatScenarios.KNOCKBACK_SWORD);
		CombatScenarios.Hit oldQuickSprint = CombatScenarios.quickSprintingHit(context, server);
		List<Double> oldResisted = CombatScenarios.pushesWithResistance(context, server, 0.5, RESISTANCE_HITS);
		LOGGER.info("Knockback with 1.8.9's rules: in the air {}, sprinting {}, Knockback I {}, a husk's Knockback I {}, "
				+ "a quick sprinting hit {}, with resistance 0.5 {}", oldAir.speed(), oldSprint.speed(), oldEnchanted, oldMob,
				oldQuickSprint.speed(), oldResisted);
		checkSpeed(oldAir.speed(), new Vec3(PUSH, -0.25 + PUSH, 0.0), "a target falling at 0.5 with 1.8.9's knockback");
		checkSpeed(oldSprint.speed(), new Vec3(PUSH + SPRINT_PUSH_1_8_9, PUSH + 0.1, 0.0), "a sprinting hit with 1.8.9's knockback");
		checkSpeed(oldEnchanted, new Vec3(PUSH + SPRINT_PUSH_1_8_9, PUSH + 0.1, 0.0), "a Knockback I hit with 1.8.9's knockback");
		checkSpeed(oldMob, new Vec3(PUSH + SPRINT_PUSH_1_8_9, PUSH + 0.1, 0.0), "a husk's Knockback I hit with 1.8.9's knockback");
		checkSpeed(oldQuickSprint.speed(), new Vec3(PUSH + SPRINT_PUSH_1_8_9, PUSH + 0.1, 0.0),
				"a quick sprinting hit with 1.8.9's knockback (the extra push at any strength)");
		check(oldResisted.stream().allMatch(push -> Math.abs(push) < TOLERANCE || Math.abs(push - PUSH) < TOLERANCE),
				"with 1.8.9's knockback, resistance 0.5 should either stop a push or leave it whole, but they were " + oldResisted);
		setVersion(context, Features.KNOCKBACK, GameVersion.CURRENT);
	}

	/** A full-strength hit with a Knockback I iron sword, not sprinting; the player gets the plain sword back afterwards. */
	private static Vec3 knockbackSwordHit(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.holdItem(context, server, CombatScenarios.KNOCKBACK_SWORD);
		try {
			return CombatScenarios.plainHit(context, server).speed();
		} finally {
			CombatScenarios.holdItem(context, server, "minecraft:iron_sword");
		}
	}

	private static void checkAttackExhaustion(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Hit current = CombatScenarios.plainHit(context, server);
		LOGGER.info("A hit with the current attack exhaustion: {}", current);
		check(Math.abs(current.exhaustion() - 0.1F) < TOLERANCE, "with the current rules a hit should cost 0.1, but " + current);

		setVersion(context, Features.ATTACK_EXHAUSTION, GameVersion.V1_8_9);
		CombatScenarios.Hit old = CombatScenarios.plainHit(context, server);
		LOGGER.info("A hit with 1.8.9's attack exhaustion: {}", old);
		check(Math.abs(old.exhaustion() - 0.3F) < TOLERANCE, "with 1.8.9's rules a hit should cost 0.3, but " + old);
		setVersion(context, Features.ATTACK_EXHAUSTION, GameVersion.CURRENT);
	}

	private static void checkDamage(final CombatScenarios.Hit hit, final float expected, final String situation) {
		check(Math.abs(hit.damage() - expected) < TOLERANCE, situation + " should deal " + expected + ", but " + hit);
	}

	private static void checkSpeed(final Vec3 speed, final Vec3 expected, final String situation) {
		check(speed.distanceTo(expected) < TOLERANCE, situation + " should leave the target at " + expected + ", but it was at " + speed);
	}

	private static void checkWeapons(final ClientGameTestContext context, final TestServerContext server) {
		float sword = weaponHit(context, server, "minecraft:iron_sword");
		float axe = weaponHit(context, server, "minecraft:diamond_axe");
		LOGGER.info("Damage of an iron sword and a diamond axe with the current weapons: {} and {}", sword, axe);
		check(Math.abs(sword - IRON_SWORD) < TOLERANCE && Math.abs(axe - 9.0F) < TOLERANCE,
				"the current weapons should deal 6 and 9, but dealt " + sword + " and " + axe);

		setVersion(context, Features.WEAPONS, GameVersion.V1_8_9);
		float oldSword = weaponHit(context, server, "minecraft:iron_sword");
		float oldAxe = weaponHit(context, server, "minecraft:diamond_axe");
		LOGGER.info("Damage of an iron sword and a diamond axe with 1.8.9's weapons: {} and {}", oldSword, oldAxe);
		check(Math.abs(oldSword - 7.0F) < TOLERANCE && Math.abs(oldAxe - 7.0F) < TOLERANCE,
				"1.8.9's weapons should deal 7 and 7, but dealt " + oldSword + " and " + oldAxe);
		setVersion(context, Features.WEAPONS, GameVersion.CURRENT);
		CombatScenarios.holdItem(context, server, "minecraft:iron_sword");
	}

	private static void checkSharpness(final ClientGameTestContext context, final TestServerContext server) {
		String sword = "minecraft:iron_sword[minecraft:enchantments={\"minecraft:sharpness\":5}]";
		float current = weaponHit(context, server, sword);
		LOGGER.info("Damage of an iron sword with Sharpness V with the current Sharpness: {}", current);
		check(Math.abs(current - (IRON_SWORD + 3.0F)) < TOLERANCE, "the current Sharpness V should add 3, but the hit dealt " + current);

		setVersion(context, Features.SHARPNESS, GameVersion.V1_8_9);
		float old = weaponHit(context, server, sword);
		LOGGER.info("Damage of an iron sword with Sharpness V with 1.8.9's Sharpness: {}", old);
		check(Math.abs(old - (IRON_SWORD + 6.25F)) < TOLERANCE, "1.8.9's Sharpness V should add 6.25, but the hit dealt " + old);
		setVersion(context, Features.SHARPNESS, GameVersion.CURRENT);
		CombatScenarios.holdItem(context, server, "minecraft:iron_sword");
	}

	private static void checkStrength(final ClientGameTestContext context, final TestServerContext server) {
		float strength = effectHit(context, server, "minecraft:strength");
		float weakness = effectHit(context, server, "minecraft:weakness");
		LOGGER.info("Damage of an iron sword under Strength I and Weakness I with the current effects: {} and {}", strength, weakness);
		check(Math.abs(strength - 9.0F) < TOLERANCE && Math.abs(weakness - 2.0F) < TOLERANCE,
				"the current Strength and Weakness should give 9 and 2, but gave " + strength + " and " + weakness);

		setVersion(context, Features.STRENGTH, GameVersion.V1_8_9);
		float oldStrength = effectHit(context, server, "minecraft:strength");
		float oldWeakness = effectHit(context, server, "minecraft:weakness");
		LOGGER.info("Damage of an iron sword under Strength I and Weakness I with 1.8.9's effects: {} and {}", oldStrength, oldWeakness);
		check(Math.abs(oldStrength - IRON_SWORD * 2.3F) < TOLERANCE && Math.abs(oldWeakness - 5.5F) < TOLERANCE,
				"1.8.9's Strength and Weakness should give 13.8 and 5.5, but gave " + oldStrength + " and " + oldWeakness);
		setVersion(context, Features.STRENGTH, GameVersion.CURRENT);
	}

	private static void checkArmor(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.wearIronArmor(context, server, "");
		try {
			float current = CombatScenarios.hurtPlayer(server, 10.0F);
			LOGGER.info("Damage taken from 10 in full iron armor with the current armor: {}", current);
			check(Math.abs(current - 6.0F) < TOLERANCE, "the current armor should leave 6 of 10, but left " + current);

			setVersion(context, Features.ARMOR, GameVersion.V1_8_9);
			float old = CombatScenarios.hurtPlayer(server, 10.0F);
			LOGGER.info("Damage taken from 10 in full iron armor with 1.8.9's armor: {}", old);
			check(Math.abs(old - 4.0F) < TOLERANCE, "1.8.9's armor should leave 4 of 10, but left " + old);
		} finally {
			setVersion(context, Features.ARMOR, GameVersion.CURRENT);
			CombatScenarios.takeOffArmor(context, server);
		}
	}

	private static void checkProtection(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.wearIronArmor(context, server, "{\"minecraft:protection\":4}");
		try {
			List<Float> current = hurtRepeatedly(server);
			LOGGER.info("Damage taken from 10 in iron armor with Protection IV with the current protection: {}", current);
			check(current.stream().allMatch(damage -> Math.abs(damage - 6.0F * (1.0F - 16.0F / 25.0F)) < TOLERANCE),
					"the current Protection IV should always leave 2.16, but left " + current);

			setVersion(context, Features.PROTECTION, GameVersion.V1_8_9);
			List<Float> old = hurtRepeatedly(server);
			LOGGER.info("Damage taken from 10 in iron armor with Protection IV with 1.8.9's protection: {}", old);
			// 1.8.9: each piece gives floor((6 + 16) / 3 * 0.75) = 5, so 20 in all, which counts as 10 to 20 at random.
			check(old.stream().allMatch(damage -> damage > 6.0F * 5.0F / 25.0F - TOLERANCE && damage < 6.0F * 15.0F / 25.0F + TOLERANCE),
					"1.8.9's Protection IV should leave between 1.2 and 3.6, but left " + old);
			check(old.stream().distinct().count() > 1, "1.8.9's protection should vary at random, but always left " + old);
		} finally {
			setVersion(context, Features.PROTECTION, GameVersion.CURRENT);
			CombatScenarios.takeOffArmor(context, server);
		}
	}

	/** A full-strength hit with {@code item}, which the player takes in hand after the version was set. */
	private static float weaponHit(final ClientGameTestContext context, final TestServerContext server, final String item) {
		CombatScenarios.holdItem(context, server, item);
		return CombatScenarios.plainHit(context, server).damage();
	}

	/** A full-strength iron sword hit under {@code effect} at level I, which starts after the version was set. */
	private static float effectHit(final ClientGameTestContext context, final TestServerContext server, final String effect) {
		server.runCommand("effect give @p " + effect + " 60 0 true");
		try {
			return CombatScenarios.plainHit(context, server).damage();
		} finally {
			server.runCommand("effect clear @p " + effect);
		}
	}

	private static List<Float> hurtRepeatedly(final TestServerContext server) {
		List<Float> damages = new java.util.ArrayList<>();
		for (int i = 0; i < PROTECTION_HITS; i++) {
			damages.add(CombatScenarios.hurtPlayer(server, 10.0F));
		}
		return damages;
	}

	private static void checkRegeneration(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Food slow = CombatScenarios.regenerate(context, server, 18, 0.0F, 85);
		CombatScenarios.Food quick = CombatScenarios.regenerate(context, server, 20, 5.0F, 40);
		LOGGER.info("Regeneration with the current rules: from 18 food for 85 ticks {}, from full food for 40 ticks {}", slow, quick);
		check(Math.abs(slow.healed() - 1.0F) < TOLERANCE && slow.food() == 17, "the current slow healing should heal 1 and cost "
				+ "6 exhaustion, which takes a food point, but " + slow);
		check(quick.healed() > 1.5F, "the current rules should heal quickly from saturation with full food, but " + quick);

		setVersion(context, Features.REGEN, GameVersion.V1_8_9);
		CombatScenarios.Food oldSlow = CombatScenarios.regenerate(context, server, 18, 0.0F, 85);
		CombatScenarios.Food oldQuick = CombatScenarios.regenerate(context, server, 20, 5.0F, 40);
		LOGGER.info("Regeneration with 1.8.9's rules: from 18 food for 85 ticks {}, from full food for 40 ticks {}", oldSlow, oldQuick);
		check(Math.abs(oldSlow.healed() - 1.0F) < TOLERANCE && oldSlow.food() == 18 && Math.abs(oldSlow.exhaustion() - 3.0F) < TOLERANCE,
				"1.8.9's healing should heal 1 for 3 exhaustion, but " + oldSlow);
		check(oldQuick.healed() == 0.0F, "1.8.9 should not heal quickly with full food, but " + oldQuick);
		setVersion(context, Features.REGEN, GameVersion.CURRENT);
	}

	private static void checkEnchantedApple(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Effects current = CombatScenarios.eatEnchantedApple(server);
		LOGGER.info("Effects of an enchanted golden apple with the current rules: {}", current);
		check(current.regeneration().equals(new CombatScenarios.Effect(1, 400)) && current.absorption().amplifier() == 3,
				"the current apple should give Regeneration II for 400 ticks and Absorption IV, but " + current);

		setVersion(context, Features.NOTCH_APPLE, GameVersion.V1_8_9);
		CombatScenarios.Effects old = CombatScenarios.eatEnchantedApple(server);
		LOGGER.info("Effects of an enchanted golden apple with 1.8.9's rules: {}", old);
		check(old.regeneration().equals(new CombatScenarios.Effect(4, 600)) && old.absorption().equals(new CombatScenarios.Effect(0, 2400))
				&& old.resistance().equals(new CombatScenarios.Effect(0, 6000)) && old.fireResistance().equals(new CombatScenarios.Effect(0, 6000)),
				"1.8.9's apple should give Regeneration V for 600 ticks, Absorption I for 2400, and Resistance and Fire Resistance "
						+ "for 6000, but " + old);
		setVersion(context, Features.NOTCH_APPLE, GameVersion.CURRENT);
	}

	private static void checkSwordBlock(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		CombatScenarios.Block current = CombatScenarios.holdSwordUp(context, server, base);
		LOGGER.info("Holding use with a sword and taking 10 damage with the current rules: {}", current);
		check(!current.using() && current.animation() == ItemUseAnimation.NONE && Math.abs(current.damage() - 10.0F) < TOLERANCE,
				"a current sword should not block, but " + current);

		setVersion(context, Features.SWORD_BLOCK, GameVersion.V1_8_9);
		CombatScenarios.Block old = CombatScenarios.holdSwordUp(context, server, base);
		LOGGER.info("Holding use with a sword and taking 10 damage with 1.8.9's rules: {}", old);
		check(old.using() && old.animation() == ItemUseAnimation.BLOCK && Math.abs(old.damage() - 5.5F) < TOLERANCE,
				"a 1.8.9 sword should block, drawn as blocking, and let 5.5 of 10 through, but " + old);
		// 1.8.9 held a sword up for at most 72000 ticks, as long as a shield now.
		check(old.remainingTicks() > 71000, "a 1.8.9 sword should be held up for 72000 ticks, but " + old);
		setVersion(context, Features.SWORD_BLOCK, GameVersion.CURRENT);
	}

	private static void checkRodHit(final ClientGameTestContext context, final TestServerContext server) {
		CombatScenarios.Rod current = CombatScenarios.castAtTarget(context, server);
		LOGGER.info("A bobber hitting the husk with the current rules: {}", current);
		check(current.hooked() && current.targetHurtTime() == 0, "a current bobber should only hook the husk, but " + current);

		setVersion(context, Features.ROD_HIT, GameVersion.V1_8_9);
		CombatScenarios.Rod old = CombatScenarios.castAtTarget(context, server);
		LOGGER.info("A bobber hitting the husk with 1.8.9's rules: {}", old);
		check(old.hooked() && old.targetHurtTime() > 0 && old.targetSpeed().horizontalDistance() > 0.1,
				"a 1.8.9 bobber should hurt the husk, push it, and hook it, but " + old);
		setVersion(context, Features.ROD_HIT, GameVersion.CURRENT);
	}

	private static void checkTargetMargin(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		// The view passes 0.05 blocks beside the armor stand's box, which is 0.5 wide.
		double side = 0.25 + 0.05;
		HitResult.Type current = CombatScenarios.pickStand(context, server, base.south(6), 3.0, side);
		LOGGER.info("Aiming 0.05 blocks beside an armor stand with the current margin: {}", current);
		check(current == HitResult.Type.MISS, "with the current margin the view should miss the armor stand, but found " + current);

		setVersion(context, Features.TARGET_MARGIN, GameVersion.V1_8_9);
		HitResult.Type old = CombatScenarios.pickStand(context, server, base.south(6), 3.0, side);
		LOGGER.info("Aiming 0.05 blocks beside an armor stand with 1.8.9's margin: {}", old);
		check(old == HitResult.Type.ENTITY, "with 1.8.9's margin the view should find the armor stand, but found " + old);
		setVersion(context, Features.TARGET_MARGIN, GameVersion.CURRENT);
	}

	private static void checkCreativeReach(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		server.runCommand("gamemode creative @a");
		try {
			// The armor stand's box starts 5.5 blocks away.
			HitResult.Type current = CombatScenarios.pickStand(context, server, base.south(10), 5.75, 0.0);
			LOGGER.info("Aiming at an armor stand 5.5 blocks away in creative mode with the current reach: {}", current);
			check(current == HitResult.Type.MISS, "the current creative reach should not reach 5.5 blocks, but found " + current);

			setVersion(context, Features.CREATIVE_REACH, GameVersion.V1_8_9);
			HitResult.Type old = CombatScenarios.pickStand(context, server, base.south(10), 5.75, 0.0);
			LOGGER.info("Aiming at an armor stand 5.5 blocks away in creative mode with 1.8.9's reach: {}", old);
			check(old == HitResult.Type.ENTITY, "1.8.9's creative reach should reach 5.5 blocks, but found " + old);
		} finally {
			setVersion(context, Features.CREATIVE_REACH, GameVersion.CURRENT);
			server.runCommand("gamemode survival @a");
		}
	}

	private static void checkHandDip(final ClientGameTestContext context) {
		float current = CombatScenarios.handHeightAfterSwing(context);
		LOGGER.info("First-person hand height two ticks after a swing with the current hand: {}", current);
		check(current < 0.5F, "the current hand should dip after a swing, but was at " + current);

		setVersion(context, Features.HAND_DIP, GameVersion.V1_8_9);
		float old = CombatScenarios.handHeightAfterSwing(context);
		LOGGER.info("First-person hand height two ticks after a swing with 1.8.9's hand: {}", old);
		check(old == 1.0F, "1.8.9's hand should stay up after a swing, but was at " + old);
		setVersion(context, Features.HAND_DIP, GameVersion.CURRENT);
	}
}
