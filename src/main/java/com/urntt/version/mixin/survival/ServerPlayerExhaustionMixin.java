package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.feature.Features;
import com.urntt.version.survival.OlderExhaustion;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** {@link Features#EXHAUSTION} for jumping and moving. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerExhaustionMixin {
	@Unique
	private static final String EXHAUST = "Lnet/minecraft/server/level/ServerPlayer;causeFoodExhaustion(F)V";

	@ModifyArg(method = "jumpFromGround", at = @At(value = "INVOKE", target = EXHAUST))
	private float version$jump(final float exhaustion) {
		return OlderExhaustion.of((ServerPlayer) (Object) this, exhaustion, OlderExhaustion.JUMP);
	}

	@ModifyArg(method = "checkMovementStatistics", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 0))
	private float version$swim(final float exhaustion) {
		return OlderExhaustion.of((ServerPlayer) (Object) this, exhaustion, OlderExhaustion.SWIM);
	}

	@ModifyArg(method = "checkMovementStatistics", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 1))
	private float version$walkUnderWater(final float exhaustion) {
		return OlderExhaustion.of((ServerPlayer) (Object) this, exhaustion, OlderExhaustion.SWIM);
	}

	@ModifyArg(method = "checkMovementStatistics", at = @At(value = "INVOKE", target = EXHAUST, ordinal = 2))
	private float version$walkInWater(final float exhaustion) {
		return OlderExhaustion.of((ServerPlayer) (Object) this, exhaustion, OlderExhaustion.SWIM);
	}

	/** What a block of sneaking and one of walking cost. */
	@ModifyExpressionValue(method = "checkMovementStatistics", at = @At(value = "CONSTANT", args = "floatValue=0.0"))
	private float version$walk(final float exhaustion) {
		return OlderExhaustion.isOlder((ServerPlayer) (Object) this) ? OlderExhaustion.WALK : exhaustion;
	}
}
