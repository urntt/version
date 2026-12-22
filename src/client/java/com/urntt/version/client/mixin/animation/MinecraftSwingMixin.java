package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.animation.LegacySwings;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.SwingAnimation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;

/**
 * {@link Features#USE_SWING}: vanilla swings the arm whenever the use key did something ({@code Minecraft.startUseItem}).
 * 1.8.9 only swung it for a click on a block ({@code MinecraftClient.doItemUse}), for casting and reeling in a fishing
 * rod ({@code FishingRodItem.method_7836}), and for lighting a creeper ({@code CreeperEntity.method_5992}).
 *
 * <p>Also draws a swing for clicks during an item's use, which every version ignores, where the player asked for it
 * ({@code VersionController.swingsOnClicks}).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftSwingMixin {
	@Unique
	private static final String SWING = "Lnet/minecraft/client/player/LocalPlayer;swing(Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/item/component/SwingAnimation;Z)Z";
	@Unique
	private static final String USE_ON_BLOCK = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItemOn(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/InteractionHand;Lnet/minecraft/world/phys/BlockHitResult;)Lnet/minecraft/world/InteractionResult;";
	@Unique
	private static final String USE_ITEM = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;useItem(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;";

	@Shadow
	public @Nullable LocalPlayer player;

	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = SWING),
			slice = @Slice(to = @At(value = "INVOKE", target = USE_ON_BLOCK)))
	private boolean version$interactWithoutSwing(final LocalPlayer player, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original,
			@Local final ItemStack heldItem, @Local final Entity entity) {
		boolean lightsCreeper = entity instanceof Creeper && heldItem.is(ItemTags.CREEPER_IGNITERS);
		return version$swing(player, hand, animation, sendToSwingingEntity, original, lightsCreeper);
	}

	@WrapOperation(method = "startUseItem", at = @At(value = "INVOKE", target = SWING),
			slice = @Slice(from = @At(value = "INVOKE", target = USE_ITEM)))
	private boolean version$useWithoutSwing(final LocalPlayer player, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original,
			@Local final ItemStack heldItem) {
		return version$swing(player, hand, animation, sendToSwingingEntity, original,
				heldItem.getItem() instanceof FishingRodItem);
	}

	@Unique
	private static boolean version$swing(final LocalPlayer player, final InteractionHand hand,
			final SwingAnimation animation, final boolean sendToSwingingEntity, final Operation<Boolean> original,
			final boolean swung1_8_9) {
		if (swung1_8_9 || !VersionRules.clientIs(Features.USE_SWING, GameVersion.V1_8_9)) {
			return original.call(player, hand, animation, sendToSwingingEntity);
		}
		return LegacySwings.withoutDrawing(() -> original.call(player, hand, animation, sendToSwingingEntity));
	}

	@ModifyExpressionValue(method = "startUseItem", at = {
			@At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;interact(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/EntityHitResult;Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/InteractionResult;"),
			@At(value = "INVOKE", target = USE_ITEM)})
	private InteractionResult version$noticeUse(final InteractionResult result) {
		LegacySwings.hideServerSwing(this.player);
		return result;
	}

	@ModifyExpressionValue(method = "startUseItem", at = @At(value = "INVOKE", target = USE_ON_BLOCK))
	private InteractionResult version$noticeUseOnBlock(final InteractionResult result) {
		if (result.consumesAction()) {
			LegacySwings.showServerSwing(this.player);
		}
		return result;
	}

	/** The first key asked for after an item in use was released is the attack key, whose clicks are thrown away. */
	@ModifyExpressionValue(method = "handleKeybinds",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;consumeClick()Z", ordinal = 0),
			slice = @Slice(from = @At(value = "INVOKE",
					target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;releaseUsingItem(Lnet/minecraft/world/entity/player/Player;)V")))
	private boolean version$swingOnClick(final boolean clicked) {
		if (clicked && VersionClient.controller().swingsOnClicks()) {
			LegacySwings.swingOnClick(this.player);
		}
		return clicked;
	}
}
