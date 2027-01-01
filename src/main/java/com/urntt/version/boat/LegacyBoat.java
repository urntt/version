package com.urntt.version.boat;

import com.urntt.version.VersionRules;
import com.urntt.version.block.LegacySupports;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * {@link Features#BOATS}: how 1.8.9 moves one boat ({@code BoatEntity.tick}). There, the server does so. Now the client of whoever
 * rows does, so that is where this runs for them, and the server only watches whether the boat hits something.
 */
public final class LegacyBoat {
	/** The seat's height for a player, whose feet are 0.6 below it now and were 0.35 below it in 1.8.9. */
	private static final double SEAT_HEIGHT = -0.3 - 0.35 + 0.6;
	private static final double SEAT_BEHIND = 0.4;
	/** The water only sees 1.8.9's size. Everything else meets the current one. */
	private static final double HALF_WIDTH = 0.75;
	private static final double HEIGHT = 0.6;
	private static final int SLICES = 5;
	private static final double DRAUGHT = 0.125;
	private static final double WEAKEST = 0.07;
	private static final double FASTEST = 0.35;
	private static final double CHANGE_TICKS = 35.0;
	/** Above this, boats splash and break. */
	private static final double FAST = 0.2975;
	private static final float INPUT = 0.98F;
	private static final float DRAG = 0.99F;
	private static final float VERTICAL_DRAG = 0.95F;
	private static final float LARGEST_TURN = 20.0F;
	private static final double SAFE_FALL = 3.0;
	private static final double TOUCHING = 1.0E-3;
	private static final int PLANKS = 3;
	private static final int STICKS = 2;

	private final AbstractBoat boat;
	private double strength = WEAKEST;
	/** How far a client has moved the boat last. */
	private Vec3 lastStep = Vec3.ZERO;

	public LegacyBoat(final AbstractBoat boat) {
		this.boat = boat;
	}

	public static boolean isOlder(final Level level) {
		return VersionRules.is(Features.BOATS, GameVersion.V1_8_9, level.isClientSide());
	}

	/** Where somebody sits, relative to the boat. */
	public static Vec3 seat(final float yaw) {
		return new Vec3(0.0, SEAT_HEIGHT, -SEAT_BEHIND).yRot(-yaw * Mth.DEG_TO_RAD);
	}

	/** Moves the boat by one tick. {@code forward} and {@code left} are 1, 0, or -1, as the keys of the player in it say. */
	public void move(final int forward, final int left) {
		Vec3 before = this.velocity();
		double speed = before.horizontalDistance();
		double inWater = this.partInWater();
		double y = inWater < 1.0 ? before.y + 0.04F * (inWater * 2.0 - 1.0) : (before.y < 0.0 ? before.y / 2.0 : before.y) + 0.007F;
		double x = before.x;
		double z = before.z;
		if (this.boat.getFirstPassenger() instanceof Player player) {
			float direction = (player.getYRot() - left * INPUT * 90.0F) * Mth.DEG_TO_RAD;
			double push = this.strength * forward * INPUT * 0.05F;
			x -= Math.sin(direction) * push;
			z += Math.cos(direction) * push;
		}
		double newSpeed = Math.sqrt(x * x + z * z);
		if (newSpeed > FASTEST) {
			x *= FASTEST / newSpeed;
			z *= FASTEST / newSpeed;
			newSpeed = FASTEST;
		}
		this.strength += ((newSpeed > speed ? FASTEST : WEAKEST) - this.strength) / CHANGE_TICKS;
		double grip = this.boat.onGround() ? 0.5 : 1.0;
		this.boat.setDeltaMovement(x * grip, y * grip, z * grip);
		this.boat.move(MoverType.SELF, this.boat.getDeltaMovement());
		if (!this.boat.horizontalCollision || speed <= FAST) {
			this.boat.setDeltaMovement(this.boat.getDeltaMovement().multiply(DRAG, VERTICAL_DRAG, DRAG));
		} else if (this.boat.level() instanceof ServerLevel level) {
			this.breakApart(level);
		}
		this.turn();
	}

	/** Whoever rowed the boat and left it has given it its speed. */
	private Vec3 velocity() {
		if (this.lastStep != Vec3.ZERO) {
			this.boat.setDeltaMovement(this.lastStep.multiply(DRAG, VERTICAL_DRAG, DRAG));
			this.lastStep = Vec3.ZERO;
		}
		return this.boat.getDeltaMovement();
	}

	private double partInWater() {
		double part = 0.0;
		for (int i = 0; i < SLICES; i++) {
			double bottom = this.boat.getY() + HEIGHT * i / SLICES - DRAUGHT;
			if (this.isInWater(bottom, bottom + HEIGHT / SLICES)) {
				part += 1.0 / SLICES;
			}
		}
		return part;
	}

	/** In 1.8.9, still water fills its block. */
	private boolean isInWater(final double bottom, final double top) {
		BlockPos from = BlockPos.containing(this.boat.getX() - HALF_WIDTH, bottom, this.boat.getZ() - HALF_WIDTH);
		BlockPos to = BlockPos.containing(this.boat.getX() + HALF_WIDTH, top, this.boat.getZ() + HALF_WIDTH);
		for (BlockPos pos : BlockPos.betweenClosed(from, to)) {
			FluidState fluid = this.boat.level().getFluidState(pos);
			if (fluid.is(FluidTags.WATER) && pos.getY() + fluid.getAmount() / (double) FluidState.AMOUNT_FULL >= bottom) {
				return true;
			}
		}
		return false;
	}

	/** Boats turn to where they go, whoever looks where. */
	private void turn() {
		double x = this.boat.getX() - this.boat.xo;
		double z = this.boat.getZ() - this.boat.zo;
		this.boat.setXRot(0.0F);
		if (x * x + z * z > 0.001) {
			float turn = Mth.wrapDegrees((float) Mth.atan2(-x, z) * Mth.RAD_TO_DEG - this.boat.getYRot());
			this.boat.setYRot(this.boat.getYRot() + Math.clamp(turn, -LARGEST_TURN, LARGEST_TURN));
		}
	}

	/** What each boat does on the server, whoever moves it: it clears snow away. */
	public void clearSnow() {
		Level level = this.boat.level();
		for (int i = 0; i < 4; i++) {
			for (int height = 0; height < 2; height++) {
				BlockPos pos = BlockPos.containing(this.boat.getX() + (i % 2 - 0.5) * 0.8, this.boat.getY() + height, this.boat.getZ() + (i / 2 - 0.5) * 0.8);
				if (level.getBlockState(pos).is(Blocks.SNOW)) {
					level.removeBlock(pos, false);
				}
			}
		}
	}

	/** A client has moved the boat by {@code step}, and does not say whether it was stopped by something. */
	public void follow(final ServerLevel level, final Vec3 step) {
		if (this.lastStep.horizontalDistance() * DRAG > FAST
				&& (this.isStopped(Direction.Axis.X, step) || this.isStopped(Direction.Axis.Z, step))) {
			this.breakApart(level);
		}
		this.lastStep = step;
	}

	private boolean isStopped(final Direction.Axis axis, final Vec3 step) {
		double before = this.lastStep.get(axis);
		double slowest = Math.abs(before) * 0.9;
		if (Math.abs(before) < 0.01 || step.get(axis) * Math.signum(before) >= slowest) {
			return false;
		}
		Vec3 further = Vec3.ZERO.with(axis, Math.signum(before) * TOUCHING);
		AABB box = this.boat.getBoundingBox().move(further);
		List<Entity> entities = this.boat.level().getEntities(this.boat, box, entity -> !entity.isSpectator() && !this.boat.isPassengerOfSameVehicle(entity));
		return !this.boat.level().noBlockCollision(this.boat, box) || !entities.isEmpty();
	}

	/** Called when the boat touches the ground. */
	public void land(final ServerLevel level) {
		if (this.boat.fallDistance > SAFE_FALL) {
			for (Entity passenger : List.copyOf(this.boat.getPassengers())) {
				passenger.causeFallDamage(this.boat.fallDistance, 1.0F, this.boat.damageSources().fall());
			}
			this.breakApart(level);
		}
	}

	private void breakApart(final ServerLevel level) {
		if (this.boat.isRemoved()) {
			return;
		}
		this.boat.kill(level);
		if (level.getGameRules().get(GameRules.ENTITY_DROPS)) {
			Item planks = this.planks();
			for (int i = 0; i < PLANKS; i++) {
				this.boat.spawnAtLocation(level, planks);
			}
			for (int i = 0; i < STICKS; i++) {
				this.boat.spawnAtLocation(level, Items.STICK);
			}
			if (this.boat instanceof AbstractChestBoat) {
				this.boat.spawnAtLocation(level, Items.CHEST);
			}
		}
	}

	/** 1.8.9 only has boats of oak. */
	private Item planks() {
		Identifier name = BuiltInRegistries.ITEM.getKey(this.boat.getPickResult().getItem());
		String planks = name.getPath().replaceAll("(_chest)?_(boat|raft)$", "_planks");
		return BuiltInRegistries.ITEM.getOptional(name.withPath(planks)).orElse(Items.OAK_PLANKS);
	}

	/** Fast boats splash on both sides of them. {@code step} is how far this one has gone in this tick. */
	public void splash(final Vec3 step) {
		double speed = step.horizontalDistance();
		if (speed <= FAST) {
			return;
		}
		double forwardX = -Math.sin(this.boat.getYRot() * Mth.DEG_TO_RAD);
		double forwardZ = Math.cos(this.boat.getYRot() * Mth.DEG_TO_RAD);
		RandomSource random = this.boat.getRandom();
		for (int i = 0; i < 1.0 + speed * 60.0; i++) {
			double somewhere = random.nextFloat() * 2.0F - 1.0F;
			boolean isAtSide = random.nextBoolean();
			double along = isAtSide ? somewhere * 0.8 : -1.0;
			double across = isAtSide ? (random.nextInt(2) * 2 - 1) * 0.7 : somewhere * 0.7;
			this.boat.level().addParticle(ParticleTypes.SPLASH, this.boat.getX() + forwardX * along - forwardZ * across, this.boat.getY() - DRAUGHT,
					this.boat.getZ() + forwardZ * along + forwardX * across, step.x, step.y, step.z);
		}
	}

	/** Returns where {@code passenger} gets out ({@code LivingEntity.dismount}): onto a block next to them, or else on top of the boat. */
	public Vec3 exit(final LivingEntity passenger) {
		Level level = this.boat.level();
		Vec3 place = new Vec3(this.boat.getX(), this.boat.getBoundingBox().maxY, this.boat.getZ());
		for (int x = -1; x <= 1; x++) {
			for (int z = -1; z < 1; z++) {
				if (x == 0 && z == 0 || !level.noBlockCollision(null, passenger.getBoundingBox().move(x, 1.0, z))) {
					continue;
				}
				Vec3 beside = passenger.position().add(x, 1.0, z);
				BlockPos ground = BlockPos.containing(beside).below();
				if (LegacySupports.holdsOnTop(level, ground)) {
					return beside;
				}
				if (LegacySupports.holdsOnTop(level, ground.below()) || level.isWaterAt(ground.below())) {
					place = beside;
				}
			}
		}
		return place;
	}
}
