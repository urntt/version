package com.urntt.version.mixin.survival;

import com.urntt.version.feature.Features;
import com.urntt.version.survival.OlderExhaustion;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#EXHAUSTION} for damage. */
@Mixin(Player.class)
public abstract class PlayerExhaustionMixin {
	@ModifyArg(method = "actuallyHurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;causeFoodExhaustion(F)V"))
	private float version$beHurt(final float exhaustion) {
		return OlderExhaustion.of((Player) (Object) this, exhaustion, OlderExhaustion.DAMAGE);
	}
}
