package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.LivingEntityInvoker;
import com.urntt.version.gametest.mixin.ParticleEngineAccessor;
import com.urntt.version.gametest.mixin.ParticleGroupAccessor;
import com.urntt.version.gametest.mixin.SingleQuadParticleAccessor;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.Potion;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.SpellParticle;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.Cow;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.Vec3;

/** Potions, the particles of effects, the bars of bosses, and what does not change places in the inventory in 1.8.9. */
public final class VersionOlderLooksGameTest implements FabricClientGameTest {
	private static final int SETTLE_TICKS = 3;
	private static final int EFFECT_TICKS = 20_000;
	private static final int SOUTH = 0;
	private static final int NORTH = 180;

	private ClientGameTestContext context;
	private TestServerContext server;
	private BlockPos feet;

	@Override
	public void runTest(final ClientGameTestContext testContext) {
		this.context = testContext;
		TestSupport.resetConfig(testContext);
		try (TestSingleplayerContext singleplayer = testContext.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			this.server = singleplayer.getServer();
			this.server.runCommand("gamerule spawn_mobs false");
			this.server.runCommand("gamemode survival @a");
			this.feet = TestSupport.feet(testContext);
			this.look(SOUTH);
			this.checkPicking();
			this.checkArmor();
			this.checkGlint();
			this.checkPotionColors();
			this.checkEffectParticles();
			this.checkOtherParticles();
			this.checkBossBars();
		}
		TestSupport.resetConfig(testContext);
	}

	private void look(final int yaw) {
		TestSupport.teleport(this.context, this.server, Vec3.atBottomCenterOf(this.feet), yaw);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private void settle() {
		waitForServer(this.context, this.server, SETTLE_TICKS);
		this.context.waitTicks(SETTLE_TICKS);
	}

	private static String name(final ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
	}

	/** Picks with the mouse and returns the chosen slot, the item in it, and how many others there are, on which both sides have to agree. */
	private String pick(final String... items) {
		this.server.runCommand("clear @a");
		this.context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		for (String item : items) {
			this.server.runCommand("item replace entity @p " + item);
		}
		this.settle();
		this.context.getInput().pressKey(options -> options.keyPickItem);
		this.settle();
		String onServer = this.server.computeOnServer(minecraft -> inventory(CombatScenarios.player(minecraft)));
		String onClient = this.context.computeOnClient(client -> inventory(client.player));
		check(onServer.equals(onClient), "both sides should have the same in the inventory, but the client has " + onClient + " and the server " + onServer);
		return onServer;
	}

	private static String inventory(final Player player) {
		return player.getInventory().getSelectedSlot() + " " + name(player.getMainHandItem());
	}

	private void checkPicking() {
		BlockPos block = this.feet.south(2).above();
		this.server.runOnServer(minecraft -> minecraft.overworld().setBlockAndUpdate(block, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState()));
		compare(this.context, Features.PICK_INVENTORY, "what is picked that is in the hotbar, there with a name, in the rest of the inventory, and nowhere", () ->
				Stream.of(this.pick("hotbar.3 with stone"), this.pick("hotbar.3 with stone[custom_name='X']"), this.pick("inventory.5 with stone"), this.pick())
						.collect(Collectors.joining(", ")), "3 stone, 3 stone, 0 air, 0 air", "3 stone, 0 air, 0 stone, 0 air");
		this.server.runCommand("gamemode creative @a");
		compare(this.context, Features.PICK_INVENTORY, "what is picked in creative mode that is in the rest of the inventory, and nowhere", () ->
				this.pick("inventory.5 with stone") + ", " + this.pick(), "0 stone, 0 stone", "0 stone, 0 stone");
		this.server.runCommand("gamemode survival @a");
		this.server.runOnServer(minecraft -> minecraft.overworld().removeBlock(block, false));
		this.server.runCommand(String.format(Locale.ROOT, "summon armor_stand %d %d %d", this.feet.getX(), this.feet.getY(), this.feet.getZ() + 2));
		compare(this.context, Features.PICK_INVENTORY, "what is picked of an armor stand that is in the hotbar", () -> this.pick("hotbar.3 with armor_stand"),
				"0 air", "3 armor_stand");
		this.server.runCommand("kill @e[type=armor_stand]");
		this.server.runCommand("clear @a");
		this.settle();
	}

	private String useArmor(final String worn, final String held) {
		this.server.runCommand("item replace entity @p armor.chest with " + worn);
		CombatScenarios.holdItem(this.context, this.server, held);
		this.context.getInput().pressKey(options -> options.keyUse);
		this.settle();
		String onServer = this.server.computeOnServer(minecraft -> armor(CombatScenarios.player(minecraft)));
		String onClient = this.context.computeOnClient(client -> armor(client.player));
		check(onServer.equals(onClient), "both sides should have the same armor, but the client has " + onClient + " and the server " + onServer);
		return onServer;
	}

	private static String armor(final Player player) {
		return name(player.getItemBySlot(EquipmentSlot.CHEST)) + " and " + name(player.getMainHandItem());
	}

	private void checkArmor() {
		compare(this.context, Features.ARMOR_SWAP, "what the player wears and holds after using armor, without other armor, with some, and with elytra", () ->
				Stream.of("air", "iron_chestplate", "elytra").map(worn -> this.useArmor(worn, "diamond_chestplate")).collect(Collectors.joining(", ")),
				"diamond_chestplate and air, iron_chestplate and diamond_chestplate, elytra and diamond_chestplate",
				"diamond_chestplate and air, diamond_chestplate and iron_chestplate, diamond_chestplate and elytra");
		compare(this.context, Features.ARMOR_SWAP, "a golden apple while wearing armor", () -> {
			this.server.runCommand("item replace entity @p armor.chest with iron_chestplate");
			CombatScenarios.holdItem(this.context, this.server, "golden_apple");
			this.context.getInput().holdKey(options -> options.keyUse);
			this.context.waitTicks(SETTLE_TICKS);
			boolean isEating = this.context.computeOnClient(client -> client.player.isUsingItem());
			this.context.getInput().releaseKey(options -> options.keyUse);
			this.context.waitTicks(SETTLE_TICKS);
			return isEating ? "is eaten" : "is not eaten";
		}, "is eaten", "is eaten");
		this.server.runCommand("clear @a");
		this.settle();
	}

	private static ItemStack potion(final Item item, final Holder<net.minecraft.world.item.alchemy.Potion> potion) {
		return PotionContents.createItemStack(item, potion);
	}

	private void checkGlint() {
		compare(this.context, Features.POTION_GLINT, "which of water, Speed, a splash and a lingering potion of it, one whose glint is off, an arrow, and an enchanted one glint", () ->
				this.context.computeOnClient(client -> {
					ItemStack off = potion(Items.POTION, Potions.SWIFTNESS);
					off.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
					ItemStack enchanted = potion(Items.POTION, Potions.WATER);
					enchanted.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
					return Stream.of(potion(Items.POTION, Potions.WATER), potion(Items.POTION, Potions.SWIFTNESS), potion(Items.SPLASH_POTION, Potions.SWIFTNESS),
							potion(Items.LINGERING_POTION, Potions.SWIFTNESS), off, potion(Items.TIPPED_ARROW, Potions.SWIFTNESS), enchanted)
							.map(stack -> stack.hasFoil() ? "yes" : "no").collect(Collectors.joining(" "));
				}), "no yes yes yes no no yes", "no no no no no no yes");
	}

	private static String hex(final int color) {
		return String.format("%06x", color & 0xFFFFFF);
	}

	private void checkPotionColors() {
		compare(this.context, Features.POTION_COLORS, "the colors of all effects", () -> this.context.computeOnClient(client -> BuiltInRegistries.MOB_EFFECT.stream()
				.filter(effect -> BuiltInRegistries.MOB_EFFECT.getId(effect) < BuiltInRegistries.MOB_EFFECT.getId(MobEffects.GLOWING.value())).map(effect -> tint(new PotionContents(Optional.empty(),
						Optional.empty(), List.of(new MobEffectInstance(BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect))), Optional.empty()))).collect(Collectors.joining(" "))),
				"7cafc6 5a6c81 d9c043 4a4217 932423 f82423 430a09 22ff4c 551d4a cd5cab 99453a e49a3a 2e5299 7f8392 1f1f23 1f1fa1 587653 484d48 4e9331 352a27 f87d23 2552a5 f82423",
				"33ebff 8bafe0 d9c043 4a4217 ffc700 f82423 a9656a fdff84 551d4a cd5cab 9146f0 ff9900 98dac0 f6f6f6 1f1f23 c2ff66 587653 484d48 87a363 736156 f87d23 2552a5 f82423");
		compare(this.context, Features.POTION_COLORS, "the colors of water, Turtle Master, and potions with Speed II and Poison, the same hidden, and in a color of its own", () ->
				this.context.computeOnClient(client -> Stream.of(new PotionContents(Potions.WATER), new PotionContents(Potions.TURTLE_MASTER), both(true, Optional.empty()),
						both(false, Optional.empty()), both(true, Optional.of(0x123456))).map(VersionOlderLooksGameTest::tint).collect(Collectors.joining(" "))),
				"385dc6 755b62 6ca594 385dc6 123456", "385dc6 8d82e6 4fd3cb 385dc6 123456");
	}

	private static PotionContents both(final boolean isVisible, final Optional<Integer> color) {
		return new PotionContents(Optional.empty(), color, List.of(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, isVisible),
				new MobEffectInstance(MobEffects.POISON, 100, 0, false, isVisible)), Optional.empty());
	}

	private static String tint(final PotionContents contents) {
		ItemStack stack = new ItemStack(Items.POTION);
		stack.set(DataComponents.POTION_CONTENTS, contents);
		return hex(new Potion().calculate(stack, null, null));
	}

	private static int color(final Particle particle) {
		SingleQuadParticleAccessor color = (SingleQuadParticleAccessor) particle;
		return ARGB.colorFromFloat(1.0F, color.versionTest$getRed(), color.versionTest$getGreen(), color.versionTest$getBlue());
	}

	/** Lets the effects of a player or a cow tick many times, and returns one in how many ticks made a particle, and the colors. */
	private String tick(final boolean isCow) {
		return this.context.computeOnClient(client -> {
			LivingEntity entity = isCow ? client.level.getEntitiesOfClass(Cow.class, client.player.getBoundingBox().inflate(16.0)).getFirst() : client.player;
			var added = ((ParticleEngineAccessor) client.particleEngine).versionTest$getNew();
			added.clear();
			for (int i = 0; i < EFFECT_TICKS; i++) {
				((LivingEntityInvoker) entity).versionTest$tickEffects();
			}
			double ratio = (double) EFFECT_TICKS / Math.max(added.size(), 1);
			String colors = added.stream().filter(SpellParticle.class::isInstance).map(particle -> hex(color(particle))).distinct().sorted().collect(Collectors.joining(" "));
			added.clear();
			return Stream.of(2, 4, 10, 15, 20, 75).min((a, b) -> Double.compare(Math.abs(Math.log(a / ratio)), Math.abs(Math.log(b / ratio)))).get() + ": " + colors;
		});
	}

	private void give(final LivingEntity entity, final boolean isAmbient, final boolean isInvisible) {
		entity.removeAllEffects();
		entity.addEffect(new MobEffectInstance(MobEffects.SPEED, EFFECT_TICKS * 10, 1, isAmbient, true));
		entity.addEffect(new MobEffectInstance(MobEffects.POISON, EFFECT_TICKS * 10, 0, isAmbient, true));
		if (isInvisible) {
			entity.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, EFFECT_TICKS * 10, 0, isAmbient, false));
		}
	}

	private void checkEffectParticles() {
		this.server.runCommand("gamerule natural_health_regeneration false");
		this.server.runCommand(String.format(Locale.ROOT, "summon cow %d %d %d {NoAI:1b,Invulnerable:1b}", this.feet.getX(), this.feet.getY(), this.feet.getZ() + 3));
		this.server.runCommand("gamemode creative @a");
		for (String who : new String[] {"everyone", "everyone through beacons", "the invisible", "the invisible through beacons"}) {
			this.server.runOnServer(minecraft -> {
				ServerPlayer player = CombatScenarios.player(minecraft);
				this.give(player, who.endsWith("beacons"), who.startsWith("the invisible"));
				this.give(player.level().getEntitiesOfClass(Cow.class, player.getBoundingBox().inflate(16.0)).getFirst(), who.endsWith("beacons"), who.startsWith("the invisible"));
			});
			this.settle();
			String older = who.equals("everyone") ? "2" : who.startsWith("everyone") ? "10" : who.equals("the invisible") ? "15" : "75";
			String current = who.equals("everyone") ? "4" : who.startsWith("everyone") ? "20" : who.equals("the invisible") ? "15" : "75";
			compare(this.context, Features.EFFECT_PARTICLES, "the particles of Speed II and Poison around " + who + ", the player and a cow", () ->
					this.tick(false) + ", " + this.tick(true), older + ": 4fd3cb, " + older + ": 5dc7b1", current + ": 33ebff 87a363, " + current + ": 33ebff 87a363");
		}
		this.server.runOnServer(minecraft -> this.give(CombatScenarios.player(minecraft), false, false));
		this.settle();
		compare(this.context, Features.POTION_COLORS, "the colors of the particles of Speed II and Poison", () -> this.tick(false), "4: 4e9331 7cafc6", "4: 33ebff 87a363");
		TestSupport.setVersion(this.context, Features.EFFECT_PARTICLES, GameVersion.V1_8_9);
		compare(this.context, Features.POTION_COLORS, "their mixed color", () -> this.tick(false), "2: 6ca594", "2: 4fd3cb");
		TestSupport.setVersion(this.context, Features.EFFECT_PARTICLES, GameVersion.CURRENT);
		this.server.runCommand("kill @e[type=cow]");
		this.server.runCommand("effect clear @a");
		this.settle();
	}

	/** The colors of all particles of effects there are, as fractions of their brightest part. */
	private String shades() {
		return this.context.computeOnClient(client -> spells(client).map(particle -> {
			int color = color(particle);
			double brightest = Math.max(Math.max(ARGB.red(color), ARGB.green(color)), ARGB.blue(color));
			return String.format(Locale.ROOT, "%.1f/%.1f/%.1f", ARGB.red(color) / brightest, ARGB.green(color) / brightest, ARGB.blue(color) / brightest);
		}).distinct().sorted().collect(Collectors.joining(" ")));
	}

	private static Stream<Particle> spells(final Minecraft client) {
		ParticleEngineAccessor engine = (ParticleEngineAccessor) client.particleEngine;
		return Stream.concat(engine.versionTest$getNew().stream(), engine.versionTest$getGroups().values().stream()
				.flatMap(group -> ((ParticleGroupAccessor) group).versionTest$getParticles().stream())).filter(SpellParticle.class::isInstance).map(Particle.class::cast);
	}

	private void checkOtherParticles() {
		compare(this.context, Features.POTION_COLORS, "the colors of splashes of Speed, Poison, and Turtle Master, and of one that cannot be brewed", () -> Stream.of("swiftness", "poison", "turtle_master", "").map(potion -> {
			int color = potion.isEmpty() ? 0x10FF20 : PotionContents.getColorOptional(BuiltInRegistries.POTION.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(potion)).getEffects()).getAsInt();
			this.context.runOnClient(client -> {
				client.particleEngine.clearParticles();
				client.level.levelEvent(2002, client.player.blockPosition().south(2), color);
			});
			return this.shades();
		}).collect(Collectors.joining(", ")), "0.6/0.9/1.0, 0.5/1.0/0.3, 1.0/0.8/0.8, 0.1/1.0/0.1", "0.2/0.9/1.0, 0.8/1.0/0.6, 0.6/0.6/1.0, 0.1/1.0/0.1");
		for (String entity : new String[] {"arrow %d %d %d {item:{id:'minecraft:tipped_arrow',count:1,components:{'minecraft:potion_contents':{potion:'minecraft:poison'}}}}",
				"area_effect_cloud %d %d %d {potion_contents:{potion:'minecraft:poison'},Radius:2.0f,Duration:400,WaitTime:0}"}) {
			this.server.runCommand("summon " + String.format(Locale.ROOT, entity, this.feet.getX(), this.feet.getY() + 1, this.feet.getZ() + 3));
			compare(this.context, Features.POTION_COLORS, "the colors of the particles of Poison around " + entity.replaceAll(" .*", ""), () -> {
				this.context.waitTicks(SETTLE_TICKS);
				this.context.runOnClient(client -> client.particleEngine.clearParticles());
				this.context.waitTicks(10);
				return this.context.computeOnClient(client -> spells(client).map(particle -> hex(color(particle))).distinct().sorted().collect(Collectors.joining(" ")));
			}, "4e9331", "87a363");
			this.server.runCommand("kill @e[type=!player]");
			this.settle();
		}
	}

	/** The bars that are drawn, with where and how wide, and the names. */
	private String bars(final String... names) {
		SpriteRecorder.clear();
		TextRecorder.clear();
		this.context.waitTicks(SETTLE_TICKS);
		int middle = this.context.computeOnClient(client -> client.getWindow().getGuiScaledWidth()) / 2;
		String bars = Stream.concat(SpriteRecorder.drawnStartingWith("boss_bar/").stream(), SpriteRecorder.drawnParts("boss_bar/").stream())
				.map(sprite -> sprite.id().getPath().replace("boss_bar/", "") + " " + (sprite.x() - middle) + " " + sprite.y() + " " + sprite.width()).sorted()
				.collect(Collectors.joining(", "));
		return bars + "; " + Stream.of(names).flatMap(name -> TextRecorder.drawn(name).stream()).map(text -> text.string() + " " + text.y() + " " + TextRecorder.looks(text.string()))
				.collect(Collectors.joining(", "));
	}

	private void checkBossBars() {
		this.server.runCommand("gamerule mob_griefing false");
		this.look(SOUTH);
		compare(this.context, Features.BOSS_BARS, "the bar of a wither with half of its health", () -> {
			this.server.runCommand(String.format(Locale.ROOT, "summon wither %d %d %d {CustomName:'First',Health:150.0f}", this.feet.getX(), this.feet.getY(), this.feet.getZ() + 8));
			this.settle();
			String bars = this.bars("First");
			this.context.takeScreenshot("version-boss-bar");
			this.server.runCommand("kill @e[type=wither]");
			this.settle();
			return bars;
		}, "pink_background -91 12 182, pink_progress -91 12 91; First 2 ffffff with a shadow",
				"purple_background -91 12 182, purple_progress -91 12 91; First 3 ffffff with a shadow");
		this.context.waitTicks(150);
		this.server.runCommand("bossbar add version:test \"Test\"");
		this.server.runCommand("bossbar set version:test players @a");
		this.server.runCommand("bossbar set version:test color red");
		this.server.runCommand("bossbar set version:test style notched_10");
		this.server.runCommand("bossbar set version:test value 40");
		this.context.waitTicks(20);
		compare(this.context, Features.BOSS_BARS, "the bar of a command", () -> this.bars("Test"),
				"pink_background -91 12 182, pink_progress -91 12 73; Test 2 ffffff with a shadow",
				"notched_10_background -91 12 182, notched_10_progress -91 12 73, red_background -91 12 182, red_progress -91 12 73; Test 3 ffffff with a shadow");
		compare(this.context, Features.BOSS_BARS, "the names over the bars of two withers and a command, and then behind the player", () -> {
			for (String name : new String[] {"First", "Second"}) {
				this.server.runCommand(String.format(Locale.ROOT, "summon wither %d %d %d {NoAI:1b,CustomName:'%s'}", this.feet.getX() + (name.equals("First") ? -3 : 3),
						this.feet.getY(), this.feet.getZ() + 10, name));
			}
			this.settle();
			String names = this.names();
			this.look(NORTH);
			this.context.waitTicks(150);
			names += " behind " + this.names();
			this.look(SOUTH);
			this.server.runCommand("kill @e[type=wither]");
			this.settle();
			return names;
		}, "1 of a wither, 0 of the command behind 0 of a wither, 1 of the command", "2 of a wither, 1 of the command behind 2 of a wither, 1 of the command");
		this.server.runCommand("bossbar remove version:test");
		TestSupport.setVersion(this.context, Features.BOSS_BARS, GameVersion.V1_8_9);
		this.server.runCommand(String.format(Locale.ROOT, "summon wither %d %d %d {NoAI:1b,CustomName:'First'}", this.feet.getX(), this.feet.getY(), this.feet.getZ() + 8));
		this.settle();
		this.server.runOnServer(minecraft -> minecraft.overworld().getAllEntities().forEach(entity -> {
			if (entity.getType() == net.minecraft.world.entity.EntityTypes.WITHER) {
				entity.discard();
			}
		}));
		this.context.waitFor(client -> client.level.getEntitiesOfClass(net.minecraft.world.entity.boss.wither.WitherBoss.class, client.player.getBoundingBox().inflate(32.0)).isEmpty());
		TextRecorder.clear();
		this.context.waitTicks(150);
		int frames = TextRecorder.count("First");
		check(frames > 90 && frames <= 100, "in 1.8.9, the bar should stay for 100 frames after the last one with the wither, but stays for " + frames);
		TestSupport.setVersion(this.context, Features.BOSS_BARS, GameVersion.CURRENT);
	}

	private String names() {
		SpriteRecorder.clear();
		TextRecorder.clear();
		this.context.waitTicks(SETTLE_TICKS);
		return (TextRecorder.drawn("First").size() + TextRecorder.drawn("Second").size()) + " of a wither, " + TextRecorder.drawn("Test").size() + " of the command";
	}
}
