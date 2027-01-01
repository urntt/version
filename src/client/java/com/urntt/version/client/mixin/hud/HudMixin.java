package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#HUD_EFFECTS}: 1.8.9's HUD drew no status effect icons ({@code InGameHud}); they came in 1.9.
 * {@link Features#OFFHAND_SLOT}: 1.8.9 had no offhand, so its hotbar had no slot for one; the offhand itself still
 * works, it is only not drawn. {@link Features#AIR_BUBBLES}: 1.8.9 drew the air bubbles only while the player's eyes
 * were in water, full ones and the one bursting, without empty ones and without a sound ({@code InGameHud}).
 * {@link Features#CROSSHAIR_F5}: 1.8.9 drew the crosshair in every view ({@code InGameHud}). {@link Features#BOAT_FOOD}:
 * 1.8.9 drew the hunger bar only without a vehicle ({@code InGameHud}). {@link Features#HEART_FLASH}: 1.7.10's hearts
 * flashed by the player's damage cooldown, and without the hearts just lost, because it never knew them on the client
 * ({@code GameGui}). {@link Features#ITEM_NAME_COLOR}: the name of a newly held item was white in 1.8.9, however rare the item
 * ({@code InGameHud.renderHeldItemName}). {@link Features#ACTION_BAR_SHADOW}: 1.8.9 drew messages above the hotbar without a
 * shadow ({@code InGameHud.render}).
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	private static final Identifier AIR_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/air_empty");
	/** 1.7.10's hearts flashed only during the first half of the damage cooldown, for 3 ticks out of 6. */
	private static final int LAST_FLASH_COOLDOWN = 10;
	private static final int FLASH_TICKS = 3;

	@Shadow
	@Final
	private Minecraft minecraft;

	@Unique
	private boolean version$legacyFlash;

	@ModifyExpressionValue(method = {"extractCrosshair", "extractItemHotbar"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
	private Object version$withoutAttackIndicator(final Object indicator) {
		return VersionRules.clientIs(Features.ATTACK_COOLDOWN, GameVersion.V1_8_9)
				&& !this.minecraft.player.getMainHandItem().has(DataComponents.MINIMUM_ATTACK_CHARGE)
				? AttackIndicatorStatus.OFF : indicator;
	}

	@WrapMethod(method = "extractEffects")
	private void version$withoutEffectIcons(final GuiGraphicsExtractor graphics, final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.HUD_EFFECTS, GameVersion.V1_8_9)) {
			original.call(graphics);
		}
	}

	@ModifyExpressionValue(method = "extractItemHotbar", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/player/Player;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
	private ItemStack version$withoutOffhandSlot(final ItemStack offhand) {
		return VersionRules.clientIs(Features.OFFHAND_SLOT, GameVersion.V1_8_9) ? ItemStack.EMPTY : offhand;
	}

	/**
	 * Vanilla's method still runs out of the water, where it forgets which bubble last popped, so that only what it draws
	 * changes: nothing out of the water, and no empty bubbles in it.
	 */
	@WrapOperation(method = "extractAirBubbles", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
	private void version$legacyBubbles(final GuiGraphicsExtractor graphics, final GuiPipeline pipeline, final Identifier sprite,
			final int x, final int y, final int width, final int height, final Operation<Void> original,
			@Local(argsOnly = true) final Player player) {
		if (!VersionRules.clientIs(Features.AIR_BUBBLES, GameVersion.V1_8_9)
				|| player.isUnderWater() && !sprite.equals(AIR_EMPTY_SPRITE)) {
			original.call(graphics, pipeline, sprite, x, y, width, height);
		}
	}

	@WrapOperation(method = "extractAirBubbles", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;playAirBubblePoppedSound(ILnet/minecraft/world/entity/player/Player;I)V"))
	private void version$withoutBubbleSound(final Hud hud, final int bubble, final Player player, final int emptyBubbles,
			final Operation<Void> original) {
		if (!VersionRules.clientIs(Features.AIR_BUBBLES, GameVersion.V1_8_9)) {
			original.call(hud, bubble, player, emptyBubbles);
		}
	}

	@ModifyExpressionValue(method = "extractCrosshair", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/CameraType;isFirstPerson()Z"))
	private boolean version$crosshairInEveryView(final boolean firstPerson) {
		return firstPerson || VersionRules.clientIs(Features.CROSSHAIR_F5, GameVersion.V1_8_9);
	}

	@WrapOperation(method = "extractPlayerHealth", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractFood(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;II)V"))
	private void version$withoutFoodInVehicle(final Hud hud, final GuiGraphicsExtractor graphics, final Player player, final int y,
			final int right, final Operation<Void> original) {
		if (!player.isPassenger() || !VersionRules.clientIs(Features.BOAT_FOOD, GameVersion.V1_8_9)) {
			original.call(hud, graphics, player, y, right);
		}
	}

	@ModifyExpressionValue(method = "extractPlayerHealth", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
			target = "Lnet/minecraft/client/gui/Hud;displayHealth:I"))
	private int version$withoutLostHearts(final int displayHealth) {
		return VersionRules.clientIs(Features.HEART_FLASH, GameVersion.V1_7_10) ? 0 : displayHealth;
	}

	/** Runs before the player's own tick counts the cooldown down, but 1.7.10's hearts were drawn after that. */
	@Inject(method = "tickPlayerHealth", at = @At("TAIL"))
	private void version$tickLegacyFlash(final CallbackInfo ci) {
		int cooldown = this.minecraft.getCameraEntity() instanceof Player player ? player.damageCooldownTime - 1 : 0;
		this.version$legacyFlash = cooldown >= LAST_FLASH_COOLDOWN && cooldown / FLASH_TICKS % 2 == 1;
	}

	@ModifyArg(method = "extractPlayerHealth", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/Hud;extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V"))
	private boolean version$flashByCooldown(final boolean blink) {
		return VersionRules.clientIs(Features.HEART_FLASH, GameVersion.V1_7_10) ? this.version$legacyFlash : blink;
	}

	@ModifyExpressionValue(method = "extractSelectedItemName", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/Rarity;color()Lnet/minecraft/ChatFormatting;"))
	private ChatFormatting version$whiteItemName(final ChatFormatting color) {
		return VersionRules.clientIs(Features.ITEM_NAME_COLOR, GameVersion.V1_8_9) ? ChatFormatting.WHITE : color;
	}

	@ModifyArg(method = "extractOverlayMessage", index = 1, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
	private Component version$withoutShadow(final Component message) {
		return VersionRules.clientIs(Features.ACTION_BAR_SHADOW, GameVersion.V1_8_9) ? message.copy().withoutShadow() : message;
	}
}
