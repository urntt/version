package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionRules;
import com.urntt.version.client.compat.SprintCompat;
import com.urntt.version.client.movement.SneakSlowdown;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * When the local player stops run sprinting. Vanilla's {@code shouldStopRunSprinting} stops it when sprinting is not
 * possible ({@code isSprintingPossible}: blindness, hunger, shallow water), without forward input, or on a horizontal
 * collision that is not minor. 1.8.9 ({@code ClientPlayerEntity.tickMovement}) stopped it when the forward input was
 * below 0.8, on any horizontal collision, and when hungry.
 *
 * <ul>
 *   <li>{@link Features#SPRINT_WALLS}: every horizontal collision counts, minor or not.</li>
 *   <li>{@link Features#SPRINT_SLOW_INPUT}: sneaking (the input times 0.3) and using an item (times 0.2) brought the
 *       forward input below 0.8, so both stopped sprinting. 1.8.9 slowed the input whenever the sneak key was held, also
 *       while flying, and for item use only when not riding.</li>
 *   <li>{@link Features#SPRINT_BLIND_WATER}: blindness only kept sprinting from starting, and water did not matter at
 *       all, so neither stops it and shallow water does not keep it from starting either.</li>
 *   <li>{@link Features#SPRINT_START}: 1.8.9 only took a forward key press as a tap of the double tap while on the
 *       ground, and only using an item cleared a first tap. Vanilla's {@code aiStep} takes it in the air too, and also
 *       clears it while walking backward or after sneaking. In the air, the forward input counts as held from the tick
 *       before, so no press starts a tap there.</li>
 * </ul>
 *
 * <p>urntt's sprint mod changes some of the same rules. Its setting wins: this mixin's priority is lower than the
 * default, so the sprint mod's handlers on the same expressions wrap these, and 1.8.9's sneaking rule gives way to its
 * "sprint while sneaking" ({@link SprintCompat}); that setting also keeps sneaking from clearing a first tap, as 1.8.9's
 * double tap does. Hunger stops sprinting the same way in both versions, so the sprint
 * mod's "sprint when hungry" is not touched. Swim sprinting has its own rules and stays vanilla.
 */
@Mixin(value = LocalPlayer.class, priority = 900)
public abstract class LocalPlayerSprintMixin {
	/** True while {@code shouldStopRunSprinting} asks {@code isSprintingPossible} and blindness does not count. */
	@Unique
	private boolean version$ignoreBlindness;
	/** What slowed the input of the tick before. */
	@Unique
	private boolean version$slowedByItem;
	@Unique
	private boolean version$slowedBySneaking;

	@Shadow
	private boolean isSlowDueToUsingItem() {
		throw new AssertionError();
	}

	@WrapMethod(method = "shouldStopRunSprinting")
	private boolean version$stopRunSprinting(final Operation<Boolean> original) {
		this.version$ignoreBlindness = VersionRules.clientIs(Features.SPRINT_BLIND_WATER, GameVersion.V1_8_9);
		boolean stop;
		try {
			stop = original.call();
		} finally {
			this.version$ignoreBlindness = false;
		}
		return stop || this.version$slowInputStops();
	}

	@ModifyExpressionValue(method = "shouldStopRunSprinting",
			at = @At(value = "FIELD", target = "Lnet/minecraft/client/player/LocalPlayer;minorHorizontalCollision:Z"))
	private boolean version$minorCollision(final boolean minor) {
		return minor && !VersionRules.clientIs(Features.SPRINT_WALLS, GameVersion.V1_8_9);
	}

	@ModifyExpressionValue(method = "isSprintingPossible",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isMobilityRestricted()Z"))
	private boolean version$blindness(final boolean restricted) {
		return restricted && !this.version$ignoreBlindness;
	}

	@ModifyExpressionValue(method = "isSprintingPossible",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isInShallowWater()Z"))
	private boolean version$shallowWater(final boolean shallow) {
		return shallow && !VersionRules.clientIs(Features.SPRINT_BLIND_WATER, GameVersion.V1_8_9);
	}

	/** Whether 1.8.9's input slowdown alone stops sprinting now. */
	@Unique
	private boolean version$slowInputStops() {
		if (!VersionRules.clientIs(Features.SPRINT_SLOW_INPUT, GameVersion.V1_8_9)) {
			return false;
		}
		LocalPlayer player = (LocalPlayer) (Object) this;
		boolean sneaking = player.input.keyPresses.shift() && !SprintCompat.sprintsWhileSneaking();
		boolean usingItem = this.isSlowDueToUsingItem() && !player.isPassenger();
		return sneaking || usingItem;
	}

	/** Remembers what slowed this tick's input, for the next tick's double tap. */
	@Inject(method = "aiStep", at = @At("TAIL"))
	private void version$rememberSlowedInput(final CallbackInfo info) {
		LocalPlayer player = (LocalPlayer) (Object) this;
		this.version$slowedByItem = this.isSlowDueToUsingItem() && !player.isPassenger();
		this.version$slowedBySneaking = SneakSlowdown.byKey(player, player.isMovingSlowly());
	}

	/**
	 * The forward input of the tick before, read before the input is updated: a press starts a tap of the double tap. The
	 * older versions compared the input after its slowdowns, so the end of a slowdown with forward held was a press too.
	 * 1.8.9 took no press in the tick after one with the sneak key, so there this only happened after using an item.
	 */
	@ModifyExpressionValue(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;hasForwardImpulse()Z", ordinal = 0))
	private boolean version$doubleTapOnGround(final boolean wasForward) {
		GameVersion version = VersionRules.client(Features.SPRINT_START);
		if (version == GameVersion.CURRENT) {
			return wasForward;
		}
		LocalPlayer player = (LocalPlayer) (Object) this;
		if (version == GameVersion.V1_8_9 && player.input.keyPresses.shift()) {
			return true;
		}
		boolean slowed = this.version$slowedByItem || this.version$slowedBySneaking && version == GameVersion.V1_7_10;
		return wasForward && !slowed || !player.onGround();
	}

	/**
	 * 1.7.10 started sprinting in the tick the sneak key came up. The current game starts it a tick later, when the server
	 * already answers that the player neither sneaks nor sprints, which stops the sprint again.
	 */
	@ModifyExpressionValue(method = "canStartSprinting",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isMovingSlowly()Z"))
	private boolean version$startAsSneakingEnds(final boolean slow) {
		return VersionRules.clientIs(Features.SPRINT_START, GameVersion.V1_7_10)
				? SneakSlowdown.byKey((LocalPlayer) (Object) this, slow) : slow;
	}

	/** The sneak key of the tick before, which clears a first tap. */
	@ModifyExpressionValue(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Input;shift()Z"),
			slice = @Slice(to = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/ClientInput;tick()V")))
	private boolean version$sneakingKeepsTap(final boolean wasSneaking) {
		return wasSneaking && VersionRules.clientIs(Features.SPRINT_START, GameVersion.CURRENT);
	}

	/** The backward key, which clears a first tap. */
	@ModifyExpressionValue(method = "aiStep",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Input;backward()Z"))
	private boolean version$backwardKeepsTap(final boolean backward) {
		return backward && VersionRules.clientIs(Features.SPRINT_START, GameVersion.CURRENT);
	}
}
