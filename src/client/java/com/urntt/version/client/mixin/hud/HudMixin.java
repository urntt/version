package com.urntt.version.client.mixin.hud;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#HUD_EFFECTS}: 1.8.9's HUD drew no status effect icons ({@code InGameHud}); they came in 1.9.
 * {@link Features#OFFHAND_SLOT}: 1.8.9 had no offhand, so its hotbar had no slot for one; the offhand itself still
 * works, it is only not drawn. {@link Features#AIR_BUBBLES}: 1.8.9 drew the air bubbles only while the player's eyes
 * were in water, full ones and the one bursting, without empty ones and without a sound ({@code InGameHud}).
 */
@Mixin(Hud.class)
public abstract class HudMixin {
	private static final Identifier AIR_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/air_empty");

	@Shadow
	@Final
	private Minecraft minecraft;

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
}
