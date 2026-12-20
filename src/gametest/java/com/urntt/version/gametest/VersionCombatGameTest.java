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

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);
			CombatScenarios.setUp(context, server, base);

			checkAttackCooldown(context, server);
			checkSweep(context, server, base);
			checkCrits(context, server);
			checkKnockback(context, server, base);
			checkAttackExhaustion(context, server);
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
}
