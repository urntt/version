package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Measures the HUD and screen features in a singleplayer world, each in both of its versions, through the sprites the
 * HUD and the inventory draw, the inventory's widgets, and where it places its image.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionHudGameTest implements FabricClientGameTest {
	private static final String SPEED_ICON = "mob_effect/speed";
	private static final String OFFHAND_SLOT = "hud/hotbar_offhand_";
	private static final String EFFECT_BACKGROUND = "container/inventory/effect_background";
	/** A screen width with less than the 32 pixels the current list needs right of the inventory. */
	private static final int NARROW_WIDTH = 213;
	private static final String AIR = "hud/air";
	private static final String AIR_EMPTY = "hud/air_empty";
	private static final Identifier BUBBLE_POP = SoundEvents.HUD_BUBBLE_POP.location();
	private static final int MAX_AIR = 300;
	/** Half the air: five bubbles. */
	private static final int HALF_AIR = 150;
	/** Ticks of losing air in which at least one bubble bursts: one bursts every 30. */
	private static final int BURST_TICKS = 40;
	/** Half of a diamond sword's durability of 1561 used. */
	private static final int SWORD_DAMAGE = 781;
	/** The survival inventory's width. */
	private static final int INVENTORY_WIDTH = 176;
	private static final int DRAW_TICKS = 3;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode survival @a");
			BlockPos base = TestSupport.feet(context);

			checkHudEffects(context, server);
			checkOffhandSlot(context, server);
			checkAttackIndicator(context, server);
			checkRecipeBook(context);
			checkInventoryEffects(context, server);
			checkAirBubbles(context, server, base);
			checkDurabilityBar(context, server);
			checkTooltipAttributes(context);
			checkItemNames(context, server);
			checkActionBar(context, server);
		}
		TestSupport.resetConfig(context);
	}

	/** The names above the hotbar after switching items. */
	private static void checkItemNames(final ClientGameTestContext context, final TestServerContext server) {
		checkItemName(context, server, "stick", "Stick", "ffffff with a shadow", "ffffff with a shadow");
		checkItemName(context, server, "nether_star", "Nether Star", "ffffff with a shadow", "55ffff with a shadow");
		checkItemName(context, server, "iron_sword[enchantments={sharpness:1}]", "Iron Sword", "ffffff with a shadow", "55ffff with a shadow");
		checkItemName(context, server, "dragon_egg[custom_name=\"Mine\"]", "Mine", "ffffff italic with a shadow", "ff55ff italic with a shadow");
		checkItemName(context, server, "nether_star[custom_name={text:\"Red\",color:\"red\"}]", "Red", "ff5555 italic with a shadow", "ff5555 italic with a shadow");
		server.runCommand("item replace entity @p weapon.mainhand with air");
	}

	private static void checkItemName(final ClientGameTestContext context, final TestServerContext server, final String item, final String name, final String older,
			final String current) {
		compare(context, Features.ITEM_NAME_COLOR, "the color of the name of " + item, () -> {
			server.runCommand("item replace entity @p weapon.mainhand with air");
			waitForServer(context, server, 2);
			TextRecorder.clear();
			server.runCommand("item replace entity @p weapon.mainhand with " + item);
			waitForServer(context, server, DRAW_TICKS);
			return TextRecorder.looks(name);
		}, older, current);
	}

	private static void checkActionBar(final ClientGameTestContext context, final TestServerContext server) {
		checkMessage(context, server, "\"Message\"", "Message", "ffffff", "ffffff with a shadow");
		checkMessage(context, server, "{text:\"\",extra:[{text:\"Green\",color:\"green\"}]}", "Green", "55ff55", "55ff55 with a shadow");
	}

	private static void checkMessage(final ClientGameTestContext context, final TestServerContext server, final String message, final String text, final String older,
			final String current) {
		compare(context, Features.ACTION_BAR_SHADOW, "the look of the message " + message + " above the hotbar", () -> {
			server.runCommand("title @a actionbar " + message);
			waitForServer(context, server, 2);
			TextRecorder.clear();
			context.waitTicks(DRAW_TICKS);
			return TextRecorder.looks(text);
		}, older, current);
	}

	private static void checkHudEffects(final ClientGameTestContext context, final TestServerContext server) {
		HudScenarios.giveSpeed(context, server);
		List<SpriteRecorder.Sprite> current = HudScenarios.drawn(context, SPEED_ICON);
		setVersion(context, Features.HUD_EFFECTS, GameVersion.V1_8_9);
		List<SpriteRecorder.Sprite> old = HudScenarios.drawn(context, SPEED_ICON);
		setVersion(context, Features.HUD_EFFECTS, GameVersion.CURRENT);
		HudScenarios.clearEffects(context, server);
		LOGGER.info("Speed's icon on the HUD, current and 1.8.9: {} and {}", current, old);
		check(current.size() == 1, "with the current HUD Speed's icon should be drawn once, but " + current);
		check(old.isEmpty(), "with 1.8.9's HUD no effect icon should be drawn, but " + old);
	}

	private static void checkOffhandSlot(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("item replace entity @p weapon.offhand with minecraft:stick");
		context.waitFor(client -> !client.player.getOffhandItem().isEmpty());
		List<SpriteRecorder.Sprite> current = HudScenarios.drawnStartingWith(context, OFFHAND_SLOT);
		setVersion(context, Features.OFFHAND_SLOT, GameVersion.V1_8_9);
		List<SpriteRecorder.Sprite> old = HudScenarios.drawnStartingWith(context, OFFHAND_SLOT);
		boolean stillHeld = context.computeOnClient(client -> !client.player.getOffhandItem().isEmpty());
		setVersion(context, Features.OFFHAND_SLOT, GameVersion.CURRENT);
		server.runCommand("item replace entity @p weapon.offhand with minecraft:air");
		LOGGER.info("The offhand's slot next to the hotbar, current and 1.8.9: {} and {}", current, old);
		check(current.size() == 1, "with the current hotbar the offhand's slot should be drawn, but " + current);
		check(old.isEmpty() && stillHeld, "with 1.8.9's hotbar the offhand's slot should not be drawn while the offhand "
				+ "still holds its item, but " + old);
	}

	/** The attack cooldown's indicator, in both places the game can draw it, and with an item that has to be charged. */
	private static void checkAttackIndicator(final ClientGameTestContext context, final TestServerContext server) {
		for (AttackIndicatorStatus status : List.of(AttackIndicatorStatus.HOTBAR, AttackIndicatorStatus.CROSSHAIR)) {
			List<SpriteRecorder.Sprite> current = HudScenarios.attackIndicator(context, server, Items.IRON_SWORD, status);
			setVersion(context, Features.ATTACK_COOLDOWN, GameVersion.V1_8_9);
			List<SpriteRecorder.Sprite> old = HudScenarios.attackIndicator(context, server, Items.IRON_SWORD, status);
			List<SpriteRecorder.Sprite> charged = HudScenarios.attackIndicator(context, server, Items.IRON_SPEAR, status);
			setVersion(context, Features.ATTACK_COOLDOWN, GameVersion.CURRENT);
			LOGGER.info("The attack indicator ({}) after a sword's hit, current and 1.8.9, and after a spear's with 1.8.9: {}, "
					+ "{} and {}", status, current, old, charged);
			check(!current.isEmpty(), "with the current attack cooldown the indicator (" + status + ") should be drawn");
			check(old.isEmpty(), "without an attack cooldown the indicator (" + status + ") should not be drawn, but " + old);
			check(!charged.isEmpty(), "a spear still has to be charged, so its indicator (" + status + ") should be drawn");
		}
		server.runCommand("item replace entity @p weapon.mainhand with minecraft:air");
	}

	private static void checkRecipeBook(final ClientGameTestContext context) {
		HudScenarios.openInventory(context);
		boolean currentButton = HudScenarios.hasRecipeBookButton(context);
		int width = HudScenarios.screenWidth(context);
		int closed = HudScenarios.leftPos(context);
		// Open the book, which the game saves, and see that 1.8.9's version keeps it hidden all the same.
		HudScenarios.clickRecipeBookButton(context);
		int open = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.RECIPE_BOOK, GameVersion.V1_8_9);
		HudScenarios.openInventory(context);
		boolean oldButton = HudScenarios.hasRecipeBookButton(context);
		int old = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.RECIPE_BOOK, GameVersion.CURRENT);
		HudScenarios.openInventory(context);
		int reopened = HudScenarios.leftPos(context);
		HudScenarios.clickRecipeBookButton(context);
		HudScenarios.closeScreen(context);
		LOGGER.info("The inventory's recipe book button and left edge, current with the book closed, open, and open again "
				+ "after 1.8.9: {}, {}, {}, and {}; 1.8.9 with the book left open: {} and {}", currentButton, closed, open,
				reopened, oldButton, old);
		int middle = (width - INVENTORY_WIDTH) / 2;
		check(currentButton && closed == middle, "the current inventory should have the recipe book button and be in the "
				+ "middle, but " + currentButton + " at " + closed);
		check(open == 177 + (width - INVENTORY_WIDTH - 200) / 2 && reopened == open, "the current inventory should move "
				+ "beside the open recipe book, and the book stay open, but it was at " + open + " and " + reopened);
		check(!oldButton && old == middle, "1.8.9's inventory should have no recipe book button and stay in the middle with "
				+ "the book left open, but " + oldButton + " at " + old);
	}

	private static void checkInventoryEffects(final ClientGameTestContext context, final TestServerContext server) {
		HudScenarios.giveSpeed(context, server);
		HudScenarios.openInventory(context);
		int width = HudScenarios.screenWidth(context);
		int current = HudScenarios.leftPos(context);
		List<SpriteRecorder.Sprite> currentBoxes = HudScenarios.drawn(context, EFFECT_BACKGROUND);
		HudScenarios.closeScreen(context);
		setVersion(context, Features.INVENTORY_EFFECTS, GameVersion.V1_8_9);
		HudScenarios.openInventory(context);
		int old = HudScenarios.leftPos(context);
		List<SpriteRecorder.Sprite> oldBoxes = HudScenarios.drawn(context, EFFECT_BACKGROUND);
		boolean oldHudIcons = !HudScenarios.drawn(context, SPEED_ICON).stream()
				.filter(sprite -> sprite.y() < 10 && sprite.x() > width - 30).toList().isEmpty();
		// 1.8.9 places the inventory again every tick, so it moves back once the effect ends.
		HudScenarios.clearEffects(context, server);
		context.waitTicks(2);
		int afterEffect = HudScenarios.leftPos(context);
		HudScenarios.giveSpeed(context, server);
		context.waitTicks(2);
		int withEffectAgain = HudScenarios.leftPos(context);
		HudScenarios.closeScreen(context);
		boolean oldNarrow = HudScenarios.showsEffectsWhenNarrow(context, NARROW_WIDTH);
		setVersion(context, Features.INVENTORY_EFFECTS, GameVersion.CURRENT);
		boolean currentNarrow = HudScenarios.showsEffectsWhenNarrow(context, NARROW_WIDTH);
		HudScenarios.clearEffects(context, server);
		LOGGER.info("The inventory's left edge and its effect boxes with Speed, current: {} and {}; 1.8.9: {} and {}, then {} "
				+ "once the effect ended and {} with it again", current, currentBoxes, old, oldBoxes, afterEffect,
				withEffectAgain);
		int middle = (width - INVENTORY_WIDTH) / 2;
		int beside = 160 + (width - INVENTORY_WIDTH - 200) / 2;
		check(current == middle && currentBoxes.size() == 1 && currentBoxes.getFirst().x() == middle + INVENTORY_WIDTH + 2,
				"the current inventory should stay in the middle with its effect on its right, but it is at " + current
						+ " with " + currentBoxes);
		check(old == beside && oldBoxes.size() == 1 && oldBoxes.getFirst().x() == beside - 124
				&& oldBoxes.getFirst().width() == 120, "1.8.9's inventory should move right with its effect in a box 120 "
						+ "wide on its left, but it is at " + old + " with " + oldBoxes);
		check(!oldHudIcons, "while 1.8.9's inventory lists the effects, the HUD should not draw their icons");
		LOGGER.info("Whether an inventory {} wide shows its effects, current and 1.8.9: {} and {}", NARROW_WIDTH, currentNarrow,
				oldNarrow);
		check(!currentNarrow && oldNarrow, "on a narrow screen only 1.8.9's inventory should show its effects, on its left, "
				+ "but the current one does: " + currentNarrow + ", and 1.8.9's: " + oldNarrow);
		check(afterEffect == middle && withEffectAgain == beside, "1.8.9's inventory should move as effects end and begin, "
				+ "but it was at " + afterEffect + " and " + withEffectAgain);
	}

	private static void checkAirBubbles(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		HudScenarios.underwater(context, server, base, HALF_AIR);
		List<SpriteRecorder.Sprite> currentFull = HudScenarios.drawn(context, AIR);
		List<SpriteRecorder.Sprite> currentEmpty = HudScenarios.drawn(context, AIR_EMPTY);
		Set<Identifier> currentSounds = BlockScenarios.soundsDuring(context, server, () -> context.waitTicks(BURST_TICKS));
		// The HUD plays each bubble's sound once until the player leaves the water, so leave it before the next run.
		HudScenarios.outOfWater(context, server, base, MAX_AIR);
		context.waitTicks(2);
		setVersion(context, Features.AIR_BUBBLES, GameVersion.V1_8_9);
		HudScenarios.underwater(context, server, base, HALF_AIR);
		List<SpriteRecorder.Sprite> oldFull = HudScenarios.drawn(context, AIR);
		List<SpriteRecorder.Sprite> oldEmpty = HudScenarios.drawn(context, AIR_EMPTY);
		Set<Identifier> oldSounds = BlockScenarios.soundsDuring(context, server, () -> context.waitTicks(BURST_TICKS));
		HudScenarios.outOfWater(context, server, base, HALF_AIR);
		List<SpriteRecorder.Sprite> oldRefilling = HudScenarios.drawnStartingWith(context, "hud/air");
		setVersion(context, Features.AIR_BUBBLES, GameVersion.CURRENT);
		HudScenarios.underwater(context, server, base, HALF_AIR);
		HudScenarios.outOfWater(context, server, base, HALF_AIR);
		List<SpriteRecorder.Sprite> currentRefilling = HudScenarios.drawnStartingWith(context, "hud/air");
		server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().setAirSupply(MAX_AIR));
		LOGGER.info("Air bubbles with half the air underwater, full and empty, current: {} and {}; 1.8.9: {} and {}; "
				+ "bubbles while the air refills, current and 1.8.9: {} and {}", currentFull.size(), currentEmpty.size(),
				oldFull.size(), oldEmpty.size(), currentRefilling.size(), oldRefilling.size());
		LOGGER.info("Sounds while the air ran out for {} ticks, current and 1.8.9: {} and {}", BURST_TICKS, currentSounds,
				oldSounds);
		check(currentFull.size() == 5 && currentEmpty.size() == 5, "with the current bubbles half the air should show 5 "
				+ "full and 5 empty bubbles, but " + currentFull + " and " + currentEmpty);
		check(oldFull.size() == 5 && oldEmpty.isEmpty(), "with 1.8.9's bubbles half the air should show 5 full bubbles and "
				+ "no empty ones, but " + oldFull + " and " + oldEmpty);
		check(currentSounds.contains(BUBBLE_POP), "with the current bubbles a bursting bubble should pop, but the client "
				+ "played " + currentSounds);
		check(!oldSounds.contains(BUBBLE_POP), "with 1.8.9's bubbles no bubble should pop, but the client played " + oldSounds);
		check(!currentRefilling.isEmpty() && oldRefilling.isEmpty(), "out of the water only the current bubbles should show "
				+ "while the air refills, but " + currentRefilling + " and " + oldRefilling);
	}

	private static void checkDurabilityBar(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("item replace entity @p hotbar.0 with minecraft:diamond_sword[minecraft:damage=" + SWORD_DAMAGE + "]");
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(0));
		context.waitFor(client -> client.player.getMainHandItem().getDamageValue() == SWORD_DAMAGE);
		int vanillaColor = context.computeOnClient(client -> ARGB.opaque(client.player.getMainHandItem().getBarColor()));
		List<FillRecorder.Fill> current = HudScenarios.hotbarBar(context);
		setVersion(context, Features.DURABILITY_BAR, GameVersion.V1_8_9);
		List<FillRecorder.Fill> old = HudScenarios.hotbarBar(context);
		setVersion(context, Features.DURABILITY_BAR, GameVersion.CURRENT);
		server.runCommand("item replace entity @p hotbar.0 with minecraft:air");
		LOGGER.info("A diamond sword's durability bar with half its durability, current and 1.8.9: {} and {}", current, old);
		// Half of 1561 durability left: the bar is 6 of 13 pixels long either way.
		check(current.size() == 2 && current.get(1).x1() - current.get(1).x0() == 6 && current.get(1).color() == vanillaColor,
				"the current bar should be 6 pixels in the current game's color " + Integer.toHexString(vanillaColor) + ", but "
						+ current);
		check(old.size() == 3 && old.get(1).x1() - old.get(1).x0() == 12 && old.get(1).color() == ARGB.color(255, 32, 64, 0)
				&& old.get(2).x1() - old.get(2).x0() == 6 && old.get(2).color() == ARGB.color(255, 128, 127, 0),
				"1.8.9's bar should be 6 pixels of red 128 and green 127 over a dark track 12 wide, but " + old);
	}

	private static void checkTooltipAttributes(final ClientGameTestContext context) {
		ItemStack sword = context.computeOnClient(client -> {
			ItemStack stack = new ItemStack(Items.DIAMOND_SWORD);
			stack.enchant(client.level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SHARPNESS),
					2);
			return stack;
		});
		ItemStack chestplate = new ItemStack(Items.DIAMOND_CHESTPLATE);
		ItemStack hoe = new ItemStack(Items.DIAMOND_HOE);
		// An amount of its own, as servers give items, is not the damage 1.8.9's sword came with.
		ItemStack special = new ItemStack(Items.DIAMOND_SWORD);
		special.set(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.builder().add(Attributes.ATTACK_DAMAGE,
				new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 20.0, AttributeModifier.Operation.ADD_VALUE),
				EquipmentSlotGroup.MAINHAND).build());

		List<Component> current = HudScenarios.tooltip(context, sword);
		setVersion(context, Features.WEAPONS, GameVersion.V1_8_9);
		List<Component> currentStrong = HudScenarios.tooltip(context, sword);
		setVersion(context, Features.TOOLTIP_ATTRIBUTES, GameVersion.V1_8_9);
		List<Component> oldStrong = HudScenarios.tooltip(context, sword);
		List<Component> oldSpecial = HudScenarios.tooltip(context, special);
		setVersion(context, Features.WEAPONS, GameVersion.CURRENT);
		List<Component> old = HudScenarios.tooltip(context, sword);
		List<Component> oldChestplate = HudScenarios.tooltip(context, chestplate);
		List<Component> oldHoe = HudScenarios.tooltip(context, hoe);
		setVersion(context, Features.TOOLTIP_ATTRIBUTES, GameVersion.CURRENT);

		LOGGER.info("The tooltip of a diamond sword with Sharpness II, current and 1.8.9: {} and {}; with 1.8.9's weapon damage: "
				+ "{} and {}", strings(current), strings(old), strings(currentStrong), strings(oldStrong));
		LOGGER.info("1.8.9's tooltips of a diamond chestplate, a diamond hoe, and a sword with 20 attack damage of its own: {}, {}, "
				+ "and {}", strings(oldChestplate), strings(oldHoe), strings(oldSpecial));
		check(hasLine(current, "item.modifiers.mainhand", null, ChatFormatting.GRAY)
				&& hasLine(current, "attribute.modifier.equals.0", "7", ChatFormatting.DARK_GREEN)
				&& hasLine(current, "attribute.modifier.equals.0", "1.6", ChatFormatting.DARK_GREEN),
				"the current tooltip should list the attack damage of 7 and the attack speed of 1.6 under the main hand's heading");
		check(hasLine(currentStrong, "attribute.modifier.equals.0", "8", ChatFormatting.DARK_GREEN),
				"with 1.8.9's weapon damage the current tooltip should list the attack damage of 8");
		check(hasNoHeading(old) && hasLine(old, "attribute.modifier.plus.0", "8.5", ChatFormatting.BLUE),
				"1.8.9's tooltip should list +8.5 attack damage (6 and Sharpness II's 2.5) in blue, without a heading");
		check(hasLine(oldStrong, "attribute.modifier.plus.0", "9.5", ChatFormatting.BLUE),
				"1.8.9's tooltip should list +9.5 attack damage with 1.8.9's weapon damage (7 and Sharpness II's 2.5)");
		check(attributeLines(old) == 1 && attributeLines(oldStrong) == 1,
				"1.8.9's tooltip of a sword should list nothing besides its attack damage, such as its attack speed");
		check(attributeLines(oldSpecial) == 1 && hasLine(oldSpecial, "attribute.modifier.plus.0", "20", ChatFormatting.BLUE),
				"1.8.9's tooltip should keep a sword's own +20 attack damage");
		check(attributeLines(oldChestplate) == 0 && attributeLines(oldHoe) == 0 && !hasBlankLine(oldChestplate)
				&& !hasBlankLine(oldHoe), "1.8.9's tooltips of a chestplate and a hoe should list no attributes, and leave no blank "
				+ "line for them");
	}

	private static List<String> strings(final List<Component> lines) {
		return lines.stream().map(Component::getString).toList();
	}

	/** How many lines tell an attribute's amount in 1.8.9's style. */
	private static long attributeLines(final List<Component> lines) {
		return lines.stream().filter(line -> line.getContents() instanceof TranslatableContents contents
				&& contents.getKey().startsWith("attribute.modifier.")).count();
	}

	private static boolean hasBlankLine(final List<Component> lines) {
		return lines.stream().anyMatch(line -> line.getString().isEmpty());
	}

	/**
	 * Whether a line, or a part of one, is the translation of {@code key}, with {@code number} as its first argument
	 * unless that is null, drawn in {@code color}, its own or the one it inherits.
	 */
	private static boolean hasLine(final List<Component> lines, final String key, final String number,
			final ChatFormatting color) {
		return lines.stream().anyMatch(line -> matches(line, key, number, color, null));
	}

	private static boolean matches(final Component part, final String key, final String number, final ChatFormatting color,
			final Integer inherited) {
		Integer drawn = part.getStyle().getColor() == null ? inherited : Integer.valueOf(part.getStyle().getColor().getValue());
		if (part.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key)
				&& (number == null || contents.getArgs().length > 0 && String.valueOf(contents.getArgs()[0]).equals(number))
				&& Integer.valueOf(TextColor.fromLegacyFormat(color).getValue()).equals(drawn)) {
			return true;
		}
		return part.getSiblings().stream().anyMatch(sibling -> matches(sibling, key, number, color, drawn));
	}

	private static boolean hasNoHeading(final List<Component> lines) {
		return lines.stream().noneMatch(line -> line.getContents() instanceof TranslatableContents contents
				&& contents.getKey().startsWith("item.modifiers."));
	}
}
