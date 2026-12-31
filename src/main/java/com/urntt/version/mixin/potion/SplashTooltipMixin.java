package com.urntt.version.mixin.potion;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.feature.Features;
import com.urntt.version.potion.OlderPotions;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentGetter;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipProvider;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#SPLASH_POTIONS}: the tooltip of a splash potion tells the time that is left of it when it is thrown. */
@Mixin(ItemStack.class)
public abstract class SplashTooltipMixin {
	@WrapOperation(method = "addToTooltip(Lnet/minecraft/core/component/DataComponentType;Lnet/minecraft/world/item/component/TooltipProvider$Getter;"
			+ "Lnet/minecraft/world/item/Item$TooltipContext;Lnet/minecraft/world/item/component/TooltipDisplay;Ljava/util/function/Consumer;"
			+ "Lnet/minecraft/world/item/TooltipFlag;)V", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/component/TooltipProvider;addToTooltip(Lnet/minecraft/world/item/Item$TooltipContext;"
					+ "Ljava/util/function/Consumer;Lnet/minecraft/world/item/TooltipFlag;Lnet/minecraft/core/component/DataComponentGetter;)V"))
	private void version$tellSplashTime(final TooltipProvider component, final Item.TooltipContext context, final Consumer<Component> lines,
			final TooltipFlag flag, final DataComponentGetter components, final Operation<Void> original,
			@Local(argsOnly = true) final DataComponentType<?> type) {
		boolean isShorter = type == DataComponents.POTION_CONTENTS && ((ItemStack) (Object) this).is(Items.SPLASH_POTION)
				&& components.get(DataComponents.POTION_DURATION_SCALE) == null && OlderPotions.isOlder(Features.SPLASH_POTIONS);
		original.call(component, context, lines, flag, isShorter ? new DataComponentGetter() {
			@Override
			@SuppressWarnings("unchecked")
			public <T> @Nullable T get(final DataComponentType<? extends T> asked) {
				return asked == DataComponents.POTION_DURATION_SCALE ? (T) (Object) OlderPotions.SPLASH_PART : components.get(asked);
			}
		} : components);
	}
}
