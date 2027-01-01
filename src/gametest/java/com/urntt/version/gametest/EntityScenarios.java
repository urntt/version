package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.gametest.mixin.ItemPickupParticleAccessor;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.PositionStep;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** How the client draws items in the world, and how it follows the positions of others. */
@SuppressWarnings("UnstableApiUsage")
final class EntityScenarios {
	private static final String MOB = "version_entity_mob";
	private static final float EAST = -90.0F;
	private static final int TIMEOUT_TICKS = 100;
	/** An id no entity of the server has. */
	private static final int CLIENT_ONLY_ID = -4711;
	/** How far apart mobs that touch are, and mobs with 0.1 blocks between them: a pig is 0.9 blocks wide. */
	private static final double PUSH_DISTANCE = 0.3;
	private static final double NEAR_DISTANCE = 1.0;
	private static final double BELOW_LADDER = 0.5;
	private static final int PUSH_TICKS = 20;
	private static final int CROWDED_TICKS = 200;
	private static final int BOUNCE_TICKS = 60;
	/** The time at which a dropped item bobs lowest. */
	private static final float LOWEST = 3.0F * Mth.HALF_PI;

	private EntityScenarios() {
	}

	/**
	 * A model that was drawn: where its middle ended up, the way its front faces, how many blocks a block of its width and
	 * of its depth take up, and the way the light sees its front face.
	 */
	record Drawn(Vec3 middle, Vec3 front, double width, double depth, Vec3 lit) {
	}

	/** Draws {@code count} of {@code item} dropped at the origin, at the lowest point of its bobbing. */
	static List<Drawn> dropped(final ClientGameTestContext context, final ItemStack item, final int count, final float age,
			final CameraRenderState camera) {
		return context.computeOnClient(client -> {
			ItemEntity entity = new ItemEntity(client.level, 0.0, 0.0, 0.0, item.copyWithCount(count));
			ItemEntityRenderState state = (ItemEntityRenderState) extract(client, entity);
			state.ageInTicks = age;
			state.bobOffset = LOWEST - age / 10.0F;
			return draw(client, state, camera);
		});
	}

	/** How far a dropped item has spun at {@code age} when it is drawn by {@link #dropped}, in radians. */
	static float spin(final float age) {
		return ItemEntity.getSpin(age, LOWEST - age / 10.0F);
	}

	/** Draws an entity that {@code factory} creates at the origin of the client's world. */
	static List<Drawn> thrown(final ClientGameTestContext context, final Function<ClientLevel, Entity> factory) {
		return thrown(context, factory, new CameraRenderState());
	}

	/** Draws an entity that {@code factory} creates at the origin of the client's world, as {@code camera} sees it. */
	static List<Drawn> thrown(final ClientGameTestContext context, final Function<ClientLevel, Entity> factory,
			final CameraRenderState camera) {
		return context.computeOnClient(client -> draw(client, extract(client, factory.apply(client.level)), camera));
	}

	/** What the game draws of an entity that is not in the world: it only needs an id. */
	private static EntityRenderState extract(final Minecraft client, final Entity entity) {
		entity.setId(CLIENT_ONLY_ID);
		return client.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
	}

	private static List<Drawn> draw(final Minecraft client, final EntityRenderState state, final CameraRenderState camera) {
		List<Drawn> drawn = new ArrayList<>();
		EntityRenderDispatcher dispatcher = client.getEntityRenderDispatcher();
		dispatcher.getRenderer(state).submit(state, new PoseStack(), recorder(drawn), camera);
		return drawn;
	}

	/** A collector that only remembers where items are drawn. */
	private static SubmitNodeCollector recorder(final List<Drawn> drawn) {
		return (SubmitNodeCollector) Proxy.newProxyInstance(EntityScenarios.class.getClassLoader(),
				new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, arguments) -> {
					if (method.getName().equals("submitItem")) {
						drawn.add(drawn(((PoseStack) arguments[0]).last()));
					}
					return method.getReturnType().isInstance(proxy) ? proxy : null;
				});
	}

	private static Drawn drawn(final PoseStack.Pose pose) {
		// Models take up the cube from 0 to 1, and flat ones show their picture to the south.
		Vector3f front = pose.pose().transformDirection(new Vector3f(0.0F, 0.0F, 1.0F));
		return new Drawn(new Vec3(pose.pose().transformPosition(new Vector3f(0.5F))), new Vec3(front).normalize(),
				pose.pose().transformDirection(new Vector3f(1.0F, 0.0F, 0.0F)).length(), front.length(), new Vec3(pose.normal().transform(new Vector3f(0.0F, 0.0F, 1.0F))).normalize());
	}

	/** How high above the feet of {@code target} an item flies when the target picks it up. */
	static double pickupHeight(final ClientGameTestContext context, final Function<Minecraft, Entity> target) {
		return context.computeOnClient(client -> {
			Entity entity = target.apply(client);
			ItemEntity item = new ItemEntity(client.level, 0.0, 0.0, 0.0, new ItemStack(Items.APPLE));
			ItemPickupParticle particle = new ItemPickupParticle(client.level, extract(client, item), entity, Vec3.ZERO);
			return ((ItemPickupParticleAccessor) particle).version$getTargetY() - entity.getY();
		});
	}

	/** A mob that only exists on the client, at {@code position}. */
	static Husk clientOnlyHusk(final Minecraft client, final Vec3 position) {
		Husk husk = new Husk(EntityTypes.HUSK, client.level);
		husk.setPos(position);
		return husk;
	}

	/**
	 * What the client makes of the positions of another entity. A mob that only the client has is told to go one block
	 * along x and then one along z in a tick each, and, {@code between} ticks later, one block up from there.
	 *
	 * @return how far it was from its start at the end of each tick since the first message
	 */
	static List<Vec3> follow(final ClientGameTestContext context, final BlockPos spot, final int between, final int ticks) {
		Vec3 start = Vec3.atBottomCenterOf(spot);
		context.runOnClient(client -> {
			Husk husk = clientOnlyHusk(client, start);
			husk.setId(CLIENT_ONLY_ID);
			client.level.addEntity(husk);
		});
		context.waitTicks(2);
		try {
			tell(context, PositionPath.stepped(List.of(new PositionStep(start.add(1.0, 0.0, 0.0), 1),
					new PositionStep(start.add(1.0, 0.0, 1.0), 1)), false));
			List<Vec3> path = new ArrayList<>();
			for (int tick = 0; tick < ticks; tick++) {
				if (tick == between) {
					tell(context, PositionPath.of(start.add(1.0, 1.0, 1.0)));
				}
				context.waitTick();
				path.add(context.computeOnClient(client -> client.level.getEntity(CLIENT_ONLY_ID).position()).subtract(start));
			}
			return path;
		} finally {
			context.runOnClient(client -> client.level.removeEntity(CLIENT_ONLY_ID, Entity.RemovalReason.DISCARDED));
		}
	}

	private static void tell(final ClientGameTestContext context, final PositionPath path) {
		context.runOnClient(client -> client.level.getEntity(CLIENT_ONLY_ID).moveOrInterpolateTo(path, 0.0F, 0.0F));
	}

	/**
	 * Puts a mob that only the client knows 0.3 blocks east of the player, inside their box.
	 *
	 * @return how far west the player is some ticks later
	 */
	static double pushedPlayer(final ClientGameTestContext context) {
		Vec3 start = context.computeOnClient(client -> {
			Husk husk = clientOnlyHusk(client, client.player.position().add(PUSH_DISTANCE, 0.0, 0.0));
			husk.setId(CLIENT_ONLY_ID);
			client.level.addEntity(husk);
			return client.player.position();
		});
		try {
			context.waitTicks(PUSH_TICKS);
			return start.x() - context.computeOnClient(client -> client.player.getX());
		} finally {
			context.runOnClient(client -> client.level.removeEntity(CLIENT_ONLY_ID, Entity.RemovalReason.DISCARDED));
		}
	}

	/** What two pigs are changed to before one pushes the other. */
	enum Pigs {
		TOUCHING(PUSH_DISTANCE), NEAR(NEAR_DISTANCE), PUSHED_ON_LADDER(PUSH_DISTANCE), PUSHER_ON_LADDER(PUSH_DISTANCE),
		PUSHED_DYING(PUSH_DISTANCE);

		private final double distance;

		Pigs(final double distance) {
			this.distance = distance;
		}
	}

	/** The speeds, away from each other, that a tick of the first of two pigs gives both of them on the server. */
	static Vec2 pushedPigs(final TestServerContext server, final BlockPos spot, final Pigs pigs) {
		return server.computeOnServer(minecraft -> withPigs(minecraft.overworld(), spot, pigs, (first, second) -> {
			first.aiStep();
			return new Vec2((float) -first.getDeltaMovement().x(), (float) second.getDeltaMovement().x());
		}));
	}

	/** Whether the damage in a crowd ever hits a pig that stands with another, where a crowd is two. */
	static boolean crowded(final TestServerContext server, final BlockPos spot, final Pigs pigs) {
		return server.computeOnServer(minecraft -> {
			GameRules rules = minecraft.overworld().getGameRules();
			int before = rules.get(GameRules.MAX_ENTITY_CRAMMING);
			rules.set(GameRules.MAX_ENTITY_CRAMMING, 1, minecraft);
			try {
				return withPigs(minecraft.overworld(), spot, pigs, (first, second) -> {
					// Each tick only has a chance of one in four.
					for (int tick = 0; tick < CROWDED_TICKS && first.getHealth() == first.getMaxHealth(); tick++) {
						first.aiStep();
					}
					return first.getHealth() < first.getMaxHealth();
				});
			} finally {
				rules.set(GameRules.MAX_ENTITY_CRAMMING, before, minecraft);
			}
		});
	}

	private static <T> T withPigs(final ServerLevel level, final BlockPos spot, final Pigs pigs, final BiFunction<Pig, Pig, T> task) {
		Pig first = pig(level, Vec3.atBottomCenterOf(spot));
		Pig second = pig(level, Vec3.atBottomCenterOf(spot).add(pigs.distance, 0.0, 0.0));
		// Both would be in the block of the ladder, so the one who is not to climb is a bit lower.
		if (pigs == Pigs.PUSHED_ON_LADDER || pigs == Pigs.PUSHER_ON_LADDER) {
			Pig climber = pigs == Pigs.PUSHED_ON_LADDER ? second : first;
			level.setBlock(spot, Blocks.LADDER.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			Pig other = climber == first ? second : first;
			other.setPos(other.position().subtract(0.0, BELOW_LADDER, 0.0));
		} else if (pigs == Pigs.PUSHED_DYING) {
			second.setHealth(0.0F);
		}
		level.addFreshEntity(first);
		level.addFreshEntity(second);
		try {
			return task.apply(first, second);
		} finally {
			first.discard();
			second.discard();
			level.removeBlock(spot, false);
		}
	}

	private static Pig pig(final ServerLevel level, final Vec3 position) {
		Pig pig = new Pig(EntityTypes.PIG, level);
		pig.setNoAi(true);
		pig.setPos(position);
		return pig;
	}

	/** Lets {@code entity} fall onto a slime block from {@code height} blocks above it, and returns how high it bounces. */
	static double bounceOnSlime(final TestServerContext server, final BlockPos spot, final double height,
			final Function<ServerLevel, Entity> factory) {
		return bounce(server, spot, Blocks.SLIME_BLOCK.defaultBlockState(), height, factory);
	}

	/** Lets {@code entity} fall onto {@code block} from {@code height} blocks above it, and returns how high it bounces. */
	static double bounce(final TestServerContext server, final BlockPos spot, final BlockState block, final double height,
			final Function<ServerLevel, Entity> factory) {
		return server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			level.setBlock(spot, block, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			double top = spot.getY() + block.getCollisionShape(level, spot).max(Direction.Axis.Y);
			Entity entity = factory.apply(level);
			entity.setPos(spot.getX() + 0.5, top + height, spot.getZ() + 0.5);
			// An item on the ground that does not move sideways only moves in every fourth tick.
			entity.setDeltaMovement(0.01, 0.0, 0.0);
			boolean landed = false;
			double highest = 0.0;
			for (int tick = 0; tick < BOUNCE_TICKS; tick++) {
				entity.tick();
				landed |= entity.onGround();
				highest = landed ? Math.max(highest, entity.getY() - top) : 0.0;
			}
			level.removeBlock(spot, false);
			TestSupport.check(landed, "the entity should have landed on " + block);
			return highest;
		});
	}

	/**
	 * An arrow from a bow with Punch II hits a husk that has just been hurt, which leaves out the push of the hit itself.
	 *
	 * @return what the enchantment adds to the speed of the husk, which resists {@code resistance} of knockback
	 */
	static Vec3 punched(final TestServerContext server, final BlockPos spot, final double resistance) {
		return server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Husk husk = new Husk(EntityTypes.HUSK, level);
			husk.setNoAi(true);
			husk.setPos(Vec3.atBottomCenterOf(spot));
			husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(resistance);
			husk.damageCooldownTime = 20;
			level.addFreshEntity(husk);
			ItemStack bow = new ItemStack(Items.BOW);
			bow.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.PUNCH), 2);
			Arrow arrow = new Arrow(level, husk.getX() - 1.0, husk.getY() + 1.0, husk.getZ(), new ItemStack(Items.ARROW), bow);
			arrow.setDeltaMovement(1.0, 0.0, 0.0);
			float health = husk.getHealth();
			arrow.tick();
			TestSupport.check(husk.getHealth() < health, "the arrow should have hit");
			Vec3 speed = husk.getDeltaMovement();
			husk.discard();
			arrow.discard();
			return speed;
		});
	}

	/**
	 * The player, who holds a fishing rod, throws a bobber at a dropped item 5 blocks away, and reels in.
	 *
	 * @return what the item's speed is of the way to the player, and what it costs, or {@code null} if the bobber passes it
	 */
	static @Nullable Reeled fishForItem(final TestServerContext server) {
		return server.computeOnServer(minecraft -> {
			ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
			ServerLevel level = player.level();
			ItemEntity item = new ItemEntity(level, player.getX() + 5.0, player.getY(), player.getZ(), new ItemStack(Items.APPLE), 0.0, 0.0, 0.0);
			level.addFreshEntity(item);
			FishingHook hook = new FishingHook(player, level, 0, 0);
			hook.setPos(item.getX() - 1.0, item.getY() + 0.2, item.getZ());
			hook.setDeltaMovement(0.5, 0.0, 0.0);
			for (int tick = 0; tick < 6 && hook.getHookedIn() == null; tick++) {
				hook.tick();
			}
			Reeled reeled = null;
			if (hook.getHookedIn() == item) {
				double way = player.getX() - hook.getX();
				int cost = hook.retrieve(player.getMainHandItem());
				reeled = new Reeled(item.getDeltaMovement().x / way, cost);
			}
			hook.discard();
			item.discard();
			return reeled;
		});
	}

	record Reeled(double share, int cost) {
	}

	/**
	 * The air a pig has on the server after a tick in {@code around}, with {@code before} of 300 before.
	 */
	static int airAfterTick(final TestServerContext server, final BlockPos spot, final int before, final Block around,
			final boolean waterBreathing) {
		return server.computeOnServer(minecraft -> {
			ServerLevel level = minecraft.overworld();
			Pig pig = pig(level, Vec3.atBottomCenterOf(spot));
			if (waterBreathing) {
				pig.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 100));
			}
			level.setBlock(spot, around.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			try {
				pig.setAirSupply(before);
				pig.baseTick();
				return pig.getAirSupply();
			} finally {
				level.removeBlock(spot, false);
			}
		});
	}

	/** What the client knows about a mob: how far it is from where it appeared, its yaw, its head's yaw, and its speed. */
	record Known(double moved, float yaw, float headYaw, double speed) {
	}

	/**
	 * Summons a mob without AI, which stands still, changes it on the server step by step, and reads what the client
	 * knows about it some ticks after each change.
	 */
	@SafeVarargs
	static List<Known> watch(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot,
			final int ticks, final Consumer<Husk>... changes) {
		teleport(context, server, Vec3.atBottomCenterOf(spot.north(3)), EAST);
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:husk %d.5 %d %d.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,"
				+ "Tags:[\"%s\"]}", spot.getX(), spot.getY(), spot.getZ(), MOB));
		AABB course = new AABB(spot).inflate(2.0);
		try {
			context.waitFor(client -> !client.level.getEntitiesOfClass(Husk.class, course).isEmpty(), TIMEOUT_TICKS);
			Husk husk = context.computeOnClient(client -> client.level.getEntitiesOfClass(Husk.class, course).getFirst());
			List<Known> known = new ArrayList<>();
			for (Consumer<Husk> change : changes) {
				server.runOnServer(minecraft -> change.accept(CombatScenarios.husk(minecraft, MOB)));
				context.waitTicks(ticks);
				known.add(context.computeOnClient(client -> new Known(husk.getX() - spot.getX() - 0.5, husk.getYRot(),
						husk.getYHeadRot(), husk.getDeltaMovement().x())));
			}
			return known;
		} finally {
			server.runOnServer(minecraft -> CombatScenarios.husk(minecraft, MOB).discard());
			context.waitTicks(2);
		}
	}
}
