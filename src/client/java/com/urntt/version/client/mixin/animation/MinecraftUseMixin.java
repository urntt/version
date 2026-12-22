package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * {@link Features#USE_DIP}: vanilla lowers the first-person hand whenever an item is used ({@code Minecraft.startUseItem}
 * calls {@code LocalPlayer.itemUsed}), so a sword dips out of its blocking pose at every click. 1.8.9 only did so when
 * the use changed the stack or its count ({@code ClientPlayerInteractionManager.interactItem} told
 * {@code MinecraftClient.doItemUse}), and in creative mode at every click on a block.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftUseMixin {
	@Unique
	private static final String ITEM_USED = "Lnet/minecraft/client/player/LocalPlayer;itemUsed(Lnet/minecraft/world/InteractionHand;)V";
	@Unique
	private static final String USE_ITEM = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";

	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = USE_ITEM))
	private InteractionResult version$noticeChange(final MultiPlayerGameMode gameMode, final Player player,
			final InteractionHand hand, final Operation<InteractionResult> original,
			@Share("changed") final LocalBooleanRef changed) {
		ItemStack before = player.getItemInHand(hand);
		int count = before.getCount();
		InteractionResult result = original.call(gameMode, player, hand);
		ItemStack after = player.getItemInHand(hand);
		changed.set(after != before || after.getCount() != count);
		return result;
	}

	@WrapWithCondition(method = "startUseItem", at = @At(value = "INVOKE", target = ITEM_USED),
			slice = @Slice(from = @At(value = "INVOKE", target = USE_ITEM)))
	private boolean version$dipOnlyWhenChanged(final LocalPlayer player, final InteractionHand hand,
			@Share("changed") final LocalBooleanRef changed) {
		return changed.get() || !VersionRules.clientIs(Features.USE_DIP, GameVersion.V1_8_9);
	}

	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;"))
	private InteractionResult version$dipInCreative(final MultiPlayerGameMode gameMode, final LocalPlayer player,
			final InteractionHand hand, final BlockHitResult hit, final Operation<InteractionResult> original) {
		InteractionResult result = original.call(gameMode, player, hand, hit);
		// 1.8.9 had no offhand, whose item vanilla only tries after the main hand's did nothing.
		if (hand == InteractionHand.MAIN_HAND && player.hasInfiniteMaterials() && !player.getItemInHand(hand).isEmpty()
				&& VersionRules.clientIs(Features.USE_DIP, GameVersion.V1_8_9)) {
			player.itemUsed(hand);
		}
		return result;
	}
}
