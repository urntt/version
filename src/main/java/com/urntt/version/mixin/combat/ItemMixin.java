package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * {@link Features#SWORD_BLOCK}: in 1.8.9, using a sword blocked ({@code SwordItem}: use action {@code BLOCK} for 72000
 * ticks), which {@code LivingEntityDamageMixin} turns into less damage. Vanilla swords cannot be used. The client and the
 * server both start using the sword, each with its own version, as for a shield. The use animation is only read for
 * drawing, so it follows the client's version.
 */
@Mixin(Item.class)
public abstract class ItemMixin {
	/** How long a sword can be held up in 1.8.9, as long as a shield now. */
	@Unique
	private static final int BLOCK_TICKS = 72000;

	@WrapMethod(method = "use")
	private InteractionResult version$blockWithSword(final Level level, final Player player, final InteractionHand hand,
			final Operation<InteractionResult> original) {
		InteractionResult result = original.call(level, player, hand);
		if (result == InteractionResult.PASS && player.getItemInHand(hand).is(ItemTags.SWORDS)
				&& VersionRules.is(Features.SWORD_BLOCK, GameVersion.V1_8_9, player)) {
			player.startUsingItem(hand);
			return InteractionResult.CONSUME;
		}
		return result;
	}

	@WrapMethod(method = "getUseDuration")
	private int version$swordBlockDuration(final ItemStack stack, final LivingEntity user, final Operation<Integer> original) {
		if (stack.is(ItemTags.SWORDS) && VersionRules.is(Features.SWORD_BLOCK, GameVersion.V1_8_9, user)) {
			return BLOCK_TICKS;
		}
		return original.call(stack, user);
	}

	@WrapMethod(method = "getUseAnimation")
	private ItemUseAnimation version$swordBlockAnimation(final ItemStack stack, final Operation<ItemUseAnimation> original) {
		if (stack.is(ItemTags.SWORDS) && VersionRules.clientIs(Features.SWORD_BLOCK, GameVersion.V1_8_9)) {
			return ItemUseAnimation.BLOCK;
		}
		return original.call(stack);
	}
}
