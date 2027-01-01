package com.urntt.version.mixin.boat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.boat.LegacyBoat;
import com.urntt.version.boat.LegacyBoatAccess;
import com.urntt.version.feature.Features;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#BOATS}: everything that a boat does by itself goes to {@link LegacyBoat}. */
@Mixin(AbstractBoat.class)
public abstract class LegacyBoatMixin extends VehicleEntity implements LegacyBoatAccess {
	@Shadow
	private boolean inputLeft;
	@Shadow
	private boolean inputRight;
	@Shadow
	private boolean inputUp;
	@Shadow
	private boolean inputDown;
	@Shadow
	private float outOfControlTicks;

	@Unique
	private final LegacyBoat version$legacyBoat = new LegacyBoat((AbstractBoat) (Object) this);

	protected LegacyBoatMixin(final EntityType<?> type, final Level level) {
		super(type, level);
	}

	@Shadow
	public abstract void setPaddleState(boolean left, boolean right);

	@Unique
	private boolean version$isOlder() {
		return LegacyBoat.isOlder(this.level());
	}

	@Override
	public LegacyBoat version$legacyBoat() {
		return this.version$legacyBoat;
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void version$startTick(final CallbackInfo ci) {
		if (this.version$isOlder()) {
			// Nobody has to leave a boat under water.
			this.outOfControlTicks = 0.0F;
			if (!this.level().isClientSide()) {
				this.version$legacyBoat.clearSnow();
			}
		}
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;floatBoat()V"))
	private void version$doNotFloat(final AbstractBoat boat, final Operation<Void> original) {
		if (!this.version$isOlder()) {
			original.call(boat);
		}
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;controlBoat()V"))
	private void version$doNotRow(final AbstractBoat boat, final Operation<Void> original) {
		if (this.version$isOlder()) {
			this.setPaddleState(false, false);
		} else {
			original.call(boat);
		}
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/boat/AbstractBoat;move("
			+ "Lnet/minecraft/world/entity/MoverType;Lnet/minecraft/world/phys/Vec3;)V"))
	private void version$move(final AbstractBoat boat, final MoverType mover, final Vec3 movement, final Operation<Void> original) {
		if (this.version$isOlder()) {
			this.version$legacyBoat.move((this.inputUp ? 1 : 0) - (this.inputDown ? 1 : 0), (this.inputLeft ? 1 : 0) - (this.inputRight ? 1 : 0));
		} else {
			original.call(boat, mover, movement);
		}
	}

	/** In 1.8.9, boats only push other ones, and nobody gets in by being touched. */
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities("
			+ "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
	private List<Entity> version$onlyBoats(final List<Entity> touched) {
		return this.version$isOlder() ? touched.stream().filter(AbstractBoat.class::isInstance).toList() : touched;
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void version$splash(final CallbackInfo ci) {
		if (this.level().isClientSide() && this.version$isOlder()) {
			this.version$legacyBoat.splash(this.position().subtract(this.xo, this.yo, this.zo));
		}
	}

	@Inject(method = "checkFallDamage", at = @At("HEAD"))
	private void version$land(final boolean onGround, final BlockState onState, final BlockPos pos, final CallbackInfo ci) {
		if (onGround && this.level() instanceof ServerLevel level && this.version$isOlder()) {
			this.version$legacyBoat.land(level);
		}
	}

	/** Anyone can push a boat, also from above. */
	@Inject(method = "push", at = @At("HEAD"), cancellable = true)
	private void version$push(final Entity entity, final CallbackInfo ci) {
		if (this.version$isOlder()) {
			super.push(entity);
			ci.cancel();
		}
	}

	/** Boats run into everything, even items. A client that rows tells the server where it got to, and may not know that. */
	@Inject(method = "canCollideWith", at = @At("HEAD"), cancellable = true)
	private void version$collide(final Entity entity, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$isOlder() && (this.level().isClientSide() || !(this.getFirstPassenger() instanceof Player))) {
			cir.setReturnValue(!this.isPassengerOfSameVehicle(entity));
		}
	}

	@Inject(method = "canAddPassenger", at = @At("HEAD"), cancellable = true)
	private void version$takeOne(final Entity passenger, final CallbackInfoReturnable<Boolean> cir) {
		if (this.version$isOlder()) {
			cir.setReturnValue(this.getPassengers().isEmpty());
		}
	}

	@Inject(method = "getPassengerAttachmentPoint", at = @At("HEAD"), cancellable = true)
	private void version$sit(final Entity passenger, final EntityDimensions dimensions, final float scale, final CallbackInfoReturnable<Vec3> cir) {
		if (this.version$isOlder()) {
			cir.setReturnValue(LegacyBoat.seat(this.getYRot()));
		}
	}

	/** In 1.8.9, passengers can look everywhere. */
	@Inject(method = "clampRotation", at = @At("HEAD"), cancellable = true)
	private void version$lookAround(final Entity passenger, final CallbackInfoReturnable<Float> cir) {
		if (this.version$isOlder()) {
			cir.setReturnValue(0.0F);
		}
	}

	@Inject(method = "getDismountLocationForPassenger", at = @At("HEAD"), cancellable = true)
	private void version$getOut(final LivingEntity passenger, final CallbackInfoReturnable<Vec3> cir) {
		if (this.version$isOlder()) {
			cir.setReturnValue(this.version$legacyBoat.exit(passenger));
		}
	}
}
