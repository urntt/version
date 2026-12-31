package com.urntt.version.mixin.potion;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.feature.Features;
import com.urntt.version.potion.OlderPotions;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#POTION_TIMES}, for everything that uses or shows a potion. */
@Mixin(Potion.class)
public abstract class PotionMixin {
	@ModifyReturnValue(method = "getEffects", at = @At("RETURN"))
	private List<MobEffectInstance> version$lastLonger(final List<MobEffectInstance> effects) {
		return OlderPotions.isOlder(Features.POTION_TIMES) ? OlderPotions.effects((Potion) (Object) this, effects) : effects;
	}
}
