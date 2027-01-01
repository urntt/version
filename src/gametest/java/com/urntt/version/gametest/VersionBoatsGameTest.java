package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.gametest.mixin.ParticleEngineAccessor;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.entity.vehicle.boat.AbstractChestBoat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * {@link Features#BOATS}: how boats swim, go, turn, and break, who sits where in them, and how they are placed and left. 1.8.9's own
 * boats went the ways that are given for it here, tick by tick, in a game test of version-forge with the same basin.
 */
public final class VersionBoatsGameTest implements FabricClientGameTest {
	private static final int DEPTH = 3;
	private static final int LENGTH = 40;
	private static final int SETTLE_TICKS = 3;
	private static final int RESTING_TICKS = 60;

	private ClientGameTestContext context;
	private TestServerContext server;
	/** A block at the surface of the water, 30 blocks before the end of the basin. */
	private BlockPos base;

	@Override
	public void runTest(final ClientGameTestContext testContext) {
		this.context = testContext;
		TestSupport.resetConfig(testContext);
		try (TestSingleplayerContext singleplayer = testContext.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			this.server = singleplayer.getServer();
			this.server.runCommand("gamerule spawn_mobs false");
			this.server.runCommand("gamemode survival @a");
			this.server.runCommand("gamerule natural_health_regeneration false");
			this.base = TestSupport.feet(testContext).offset(0, DEPTH + 1, 12);
			this.fillAll(-7, -DEPTH, -7, 7, 0, LENGTH + 1, "stone");
			this.water(-6, 1 - DEPTH, -6, 6, 0, LENGTH);
			waitForServer(testContext, this.server, RESTING_TICKS);
			this.checkSwimming();
			this.checkRowing();
			this.checkSitting();
			this.checkCrashes();
			this.checkFalls();
			this.checkDiving();
			this.checkOthers();
			this.checkPlacing();
			this.checkSplashes();
			this.checkDrawing();
		}
		TestSupport.resetConfig(testContext);
	}

	private void fillAll(final int x0, final int y0, final int z0, final int x1, final int y1, final int z1, final String block) {
		fill(this.server, this.base.offset(x0, y0, z0), this.base.offset(x1, y1, z1), "minecraft:" + block);
	}

	private void water(final int x0, final int y0, final int z0, final int x1, final int y1, final int z1) {
		this.fillAll(x0, y0, z0, x1, y1, z1, "water");
	}

	private Vec3 at(final double x, final double y, final double z) {
		return Vec3.atLowerCornerOf(this.base).add(0.5 + x, y, 0.5 + z);
	}

	private <T> T onServer(final Function<ServerLevel, T> what) {
		return this.server.computeOnServer(minecraft -> what.apply(minecraft.overworld()));
	}

	/** Adds a boat that points to the south. */
	private static AbstractBoat boat(final ServerLevel level, final EntityType<? extends AbstractBoat> type, final Vec3 pos) {
		AbstractBoat boat = type.create(level, EntitySpawnReason.COMMAND);
		boat.setInitialPos(pos.x, pos.y, pos.z);
		level.addFreshEntity(boat);
		return boat;
	}

	private static List<? extends AbstractBoat> boats(final ServerLevel level) {
		return level.getEntities(EntityTypeTest.forClass(AbstractBoat.class), boat -> !boat.isRemoved());
	}

	/** Takes everything away but the player, who stands beside the basin. */
	private void clean() {
		this.server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			player.stopRiding();
			player.setHealth(player.getMaxHealth());
			for (Entity entity : minecraft.overworld().getEntities(EntityTypeTest.forClass(Entity.class), entity -> entity != player)) {
				entity.discard();
			}
		});
		this.context.waitFor(client -> client.player.getVehicle() == null);
		TestSupport.teleport(this.context, this.server, this.at(-7.0, 1.0, 0.0), 0);
		waitForServer(this.context, this.server, SETTLE_TICKS);
	}

	/** Puts the player into a new boat. */
	private void board(final EntityType<? extends AbstractBoat> type, final Vec3 pos) {
		this.clean();
		this.server.runOnServer(minecraft -> {
			ServerPlayer player = CombatScenarios.player(minecraft);
			check(player.startRiding(boat(minecraft.overworld(), type, pos)), "the player should get into the boat");
		});
		this.context.waitFor(client -> client.player.getVehicle() instanceof AbstractBoat);
	}

	private static String numbers(final Stream<Double> numbers, final int digits) {
		return numbers.map(number -> String.format(Locale.ROOT, "%." + digits + "f", number + 0.0).replaceAll("^-(0\\.?0*)$", "$1")).collect(Collectors.joining(" "));
	}

	private static String numbers(final Vec3 vector) {
		return numbers(Stream.of(vector.x, vector.y, vector.z), 3);
	}

	/** The heights of an empty boat in every fifth tick. */
	private String heights(final double start, final int ticks) {
		this.clean();
		return this.onServer(level -> {
			AbstractBoat boat = boat(level, EntityTypes.OAK_BOAT, this.at(0.0, start, 0.0));
			List<Double> heights = new ArrayList<>();
			for (int tick = 1; tick <= ticks; tick++) {
				boat.setOldPosAndRot();
				boat.tick();
				if (tick % 5 == 0) {
					heights.add(boat.getY() - this.base.getY());
				}
			}
			return numbers(heights.stream(), 3);
		});
	}

	private void checkSwimming() {
		compare(this.context, Features.BOATS, "how high a boat is that falls into water", () -> this.heights(1.0, 40),
				"0.888 0.772 0.864 0.963 0.859 0.822 0.928 0.868", "0.535 0.523 0.520 0.523 0.524 0.524 0.523 0.523");
		compare(this.context, Features.BOATS, "how a boat rises from the ground below the water", () -> this.heights(-1.0, 30),
				"-0.902 -0.667 -0.328 0.094 0.578 1.117", "-1.320 -1.847 -2.000 -2.000 -2.000 -2.000");
	}

	/**
	 * Rows a boat on the client without waiting for ticks, and returns where it is and where it points in every fifth one.
	 *
	 * @param legs what the player does: how many ticks, where they look, and which of the keys forward, backward, left, and right they hold
	 */
	private String row(final double z, final String... legs) {
		this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, z));
		Vec3 start = this.at(0.0, 0.9, z);
		return this.context.computeOnClient(client -> {
			AbstractBoat boat = (AbstractBoat) client.player.getVehicle();
			boat.setPos(start);
			boat.setDeltaMovement(Vec3.ZERO);
			boat.setYRot(0.0F);
			List<Double> way = new ArrayList<>();
			for (String leg : legs) {
				String[] parts = leg.split(" ");
				String keys = parts.length > 2 ? parts[2] : "";
				client.player.setYRot(Float.parseFloat(parts[1]));
				for (int tick = 1; tick <= Integer.parseInt(parts[0]); tick++) {
					boat.setInput(keys.contains("l"), keys.contains("r"), keys.contains("f"), keys.contains("b"));
					boat.setOldPosAndRot();
					boat.tick();
					if (tick % 10 == 0) {
						way.addAll(List.of(boat.getX() - start.x, boat.getZ() - start.z, (double) boat.getYRot()));
					}
				}
			}
			return numbers(way.stream(), 3);
		});
	}

	private void checkRowing() {
		compare(this.context, Features.BOATS, "where a boat goes forward, and points to", () -> this.row(-5.0, "50 0 f"),
				"0.000 0.243 0.000 0.000 1.116 0.000 0.000 2.808 0.000 0.000 5.426 0.000 0.000 8.845 0.000",
				"0.000 1.680 0.000 0.000 4.872 0.000 0.000 8.591 0.000 0.000 12.493 0.000 0.000 16.458 0.000");
		compare(this.context, Features.BOATS, "where a boat goes back, and then to where the player looks", () -> this.row(10.0, "20 0 b", "20 90 f"),
				"0.000 -0.243 -60.000 0.000 -1.116 -180.000 -0.539 -2.269 -222.075 -2.114 -3.312 -244.151",
				"0.000 -0.210 0.000 0.000 -0.609 0.000 0.000 0.788 0.000 0.000 3.881 0.000");
		compare(this.context, Features.BOATS, "where a boat goes forward, to the left, and by itself", () -> this.row(-5.0, "50 0 f", "10 0 fl", "20 0"),
				"0.000 0.243 0.000 0.000 1.116 0.000 0.000 2.808 0.000 0.000 5.426 0.000 0.000 8.845 0.000 0.757 12.182 -23.102 2.053 15.219 -23.102 3.225 17.965 -23.102", "0.000 1.680 0.000 0.000 4.872 0.000 0.000 8.591 0.000 0.000 12.493 0.000 0.000 16.458 0.000 0.341 20.382 -41.381 "
						+ "0.890 22.575 -79.561 1.082 23.340 -92.873");
	}

	private void checkSitting() {
		compare(this.context, Features.BOATS, "where the player sits, how far they can turn around, and whether their hands are free while they row", () -> {
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			String seats = numbers(this.server.computeOnServer(minecraft -> {
				Entity player = CombatScenarios.player(minecraft);
				player.getVehicle().positionRider(player);
				return player.position().subtract(player.getVehicle().position());
			}));
			seats += ", " + this.context.computeOnClient(client -> {
				client.player.getVehicle().positionRider(client.player);
				String seat = numbers(client.player.position().subtract(client.player.getVehicle().position()));
				float front = client.player.getVehicle().getYRot();
				client.player.setYRot(front);
				client.player.turn(1000.0, 0.0);
				return seat + ", " + numbers(Stream.of((double) client.player.getYRot() - front), 0);
			});
			this.context.getInput().holdKey(options -> options.keyUp);
			this.context.waitTicks(SETTLE_TICKS);
			boolean areBusy = this.context.computeOnClient(client -> client.player.isHandsBusy());
			this.context.getInput().releaseKey(options -> options.keyUp);
			return seats + ", " + (areBusy ? "busy" : "free");
		}, "0.000 -0.650 -0.400, 0.000 -0.650 -0.400, 150, free", "0.000 -0.413 0.000, 0.000 -0.413 0.000, 105, busy");
		compare(this.context, Features.BOATS, "where the player gets out, from the middle of the water, next to a block on the left, and on the right", () ->
				Stream.of(0, -1, 1).map(side -> {
					if (side != 0) {
						this.fillAll(side, 0, 0, side, 0, 0, "stone");
					}
					this.board(EntityTypes.OAK_BOAT, this.at(side * -0.25, 0.885, 0.0));
					String place = this.server.computeOnServer(minecraft -> {
						ServerPlayer player = CombatScenarios.player(minecraft);
						Entity boat = player.getVehicle();
						Vec3 pos = this.at(side * -0.25, 0.885, 0.0);
						boat.setPos(pos);
						boat.setYRot(0.0F);
						player.setYRot(0.0F);
						boat.positionRider(player);
						player.stopRiding();
						return numbers(player.position().subtract(pos));
					});
					this.water(side, 0, 0, side, 0, 0);
					return place;
				}).collect(Collectors.joining(", ")), "1.000 0.350 -0.400, -1.000 0.350 -0.400, 1.000 0.350 -0.400", "0.000 0.563 0.000, 0.000 0.563 0.000, 0.000 0.563 0.000");
	}

	private String wreck() {
		return this.onServer(level -> boats(level).isEmpty() ? level.getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> true).stream()
				.map(ItemEntity::getItem).collect(Collectors.groupingBy(item -> BuiltInRegistries.ITEM.getKey(item.getItem()).getPath(),
						TreeMap::new, Collectors.summingInt(ItemStack::getCount))).toString() : "whole");
	}

	/** Rows forward with the keys until the boat breaks or stands still, and returns what is left of it. */
	private String rowInto(final EntityType<? extends AbstractBoat> type, final double z) {
		this.board(type, this.at(0.0, 0.9, z));
		this.context.runOnClient(client -> client.player.setYRot(0.0F));
		this.context.getInput().holdKey(options -> options.keyUp);
		Supplier<Double> way = () -> this.context.computeOnClient(client -> client.player.getZ());
		double last = -Double.MAX_VALUE;
		for (double now = way.get(); now > last && this.context.computeOnClient(client -> client.player.isPassenger()); now = way.get()) {
			last = now;
			this.context.waitTicks(SETTLE_TICKS);
		}
		this.context.getInput().releaseKey(options -> options.keyUp);
		waitForServer(this.context, this.server, SETTLE_TICKS);
		return this.wreck();
	}

	/** Waits until the player is out of their boat, before they can pick up what is left of it, or at most for {@code ticks}. */
	private void ride(final int ticks) {
		for (int tick = 0; tick < ticks && this.server.computeOnServer(minecraft -> CombatScenarios.player(minecraft).isPassenger()); tick++) {
			waitForServer(this.context, this.server, 1);
		}
	}

	private void checkCrashes() {
		this.fillAll(-6, 1, 12, 6, 1, 12, "stone");
		compare(this.context, Features.BOATS, "what is left of boats that are rowed against a wall, from far away and from nearby", () -> {
			String wrecks = this.rowInto(EntityTypes.OAK_BOAT, 0.0) + ", " + this.rowInto(EntityTypes.BAMBOO_RAFT, 0.0);
			return wrecks + ", " + this.rowInto(EntityTypes.SPRUCE_CHEST_BOAT, 0.0) + ", " + this.rowInto(EntityTypes.OAK_BOAT, 10.0);
		}, "{oak_planks=3, stick=2}, {bamboo_planks=3, stick=2}, {chest=1, spruce_planks=3, stick=2}, whole", "whole, whole, whole, whole");
		this.fillAll(-6, 1, 12, 6, 1, 12, "air");
		compare(this.context, Features.BOATS, "what is left of a boat that hits an apple", () -> {
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			this.server.runOnServer(minecraft -> {
				Vec3 pos = this.at(0.0, 1.0, 12.0);
				ItemEntity apple = new ItemEntity(minecraft.overworld(), pos.x, pos.y, pos.z, new ItemStack(Items.APPLE));
				apple.setDeltaMovement(Vec3.ZERO);
				apple.setNoGravity(true);
				apple.setNeverPickUp();
				minecraft.overworld().addFreshEntity(apple);
			});
			this.context.runOnClient(client -> client.player.setYRot(0.0F));
			this.context.getInput().holdKey(options -> options.keyUp);
			this.ride(70);
			this.context.getInput().releaseKey(options -> options.keyUp);
			return this.wreck();
		}, "{apple=1, oak_planks=3, stick=2}", "whole");
		this.server.runCommand("gamerule entity_drops false");
		this.fillAll(-6, 1, 12, 6, 1, 12, "stone");
		compare(this.context, Features.BOATS, "the same without drops", () -> this.rowInto(EntityTypes.OAK_BOAT, 0.0), "{}", "whole");
		this.fillAll(-6, 1, 12, 6, 1, 12, "air");
		this.server.runCommand("gamerule entity_drops true");
	}

	private void checkFalls() {
		this.fillAll(-6, 0, 0, 6, 0, 10, "stone");
		// Whether a fall of 3.2 blocks hurts at all is up to another feature, Fall Damage Rounding.
		for (double height : new double[] {2.9, 3.2, 6.0}) {
			compare(this.context, Features.BOATS, "what is left of a boat and its passenger after " + height + " blocks", () -> {
				this.board(EntityTypes.OAK_BOAT, this.at(0.0, 1.0 + height, 5.0));
				this.ride(RESTING_TICKS);
				return this.wreck() + ", " + numbers(this.server.computeOnServer(minecraft -> Stream.of((double) CombatScenarios.player(minecraft).getHealth())), 0);
			}, height < 3.0 ? "whole, 20" : height < 4.0 ? "{oak_planks=3, stick=2}, 20" : "{oak_planks=3, stick=2}, 17", "whole, 20");
		}
		compare(this.context, Features.BOATS, "what an empty boat leaves of the snow below it", () -> {
			this.clean();
			this.fillAll(-2, 1, 3, 2, 1, 7, "snow");
			this.server.runOnServer(minecraft -> boat(minecraft.overworld(), EntityTypes.OAK_BOAT, this.at(0.0, 1.2, 5.0)));
			waitForServer(this.context, this.server, SETTLE_TICKS);
			int left = this.onServer(level -> (int) BlockPos.betweenClosedStream(this.base.offset(-2, 1, 3), this.base.offset(2, 1, 7))
					.filter(pos -> level.getBlockState(pos).is(Blocks.SNOW)).count());
			this.fillAll(-2, 1, 3, 2, 1, 7, "air");
			return left + " of 25";
		}, "24 of 25", "25 of 25");
		this.water(-6, 0, 0, 6, 0, 10);
	}

	private void checkDiving() {
		this.fillAll(-3, 0, -3, 3, 0, 3, "stone");
		compare(this.context, Features.BOATS, "whether the player is still in a boat after 70 ticks under water", () -> {
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, -1.5, 0.0));
			waitForServer(this.context, this.server, 70);
			return this.context.computeOnClient(client -> client.player.isPassenger() ? "yes" : "no");
		}, "yes", "no");
		this.clean();
		this.water(-3, 0, -3, 3, 0, 3);
	}

	private void checkOthers() {
		compare(this.context, Features.BOATS, "how many pigs are in a boat that touches one, and how many are with the player", () -> {
			this.clean();
			this.server.runOnServer(minecraft -> {
				Pig pig = pig(minecraft.overworld(), this.at(0.9, 0.9, 0.0));
				pig.setNoAi(true);
				boat(minecraft.overworld(), EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			});
			waitForServer(this.context, this.server, SETTLE_TICKS);
			String touched = String.valueOf((int) this.onServer(level -> boats(level).getFirst().getPassengers().size()));
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			return touched + " " + this.onServer(level -> {
				pig(level, this.at(0.0, 2.0, 0.0)).startRiding(boats(level).getFirst());
				return boats(level).getFirst().getPassengers().size() - 1;
			});
		}, "0 0", "1 1");
		compare(this.context, Features.BOATS, "whether somebody above a boat pushes it, and somebody below it", () -> {
			this.clean();
			return this.onServer(level -> Stream.of(0.3, -0.3).map(height -> {
				AbstractBoat boat = boat(level, EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
				boat.push(pig(level, this.at(0.5, 0.9 + height, 0.0)));
				return String.valueOf(boat.getDeltaMovement().x != 0.0);
			}).collect(Collectors.joining(" ")));
		}, "true true", "false true");
	}

	private static Pig pig(final ServerLevel level, final Vec3 pos) {
		Pig pig = new Pig(EntityTypes.PIG, level);
		pig.setPos(pos);
		level.addFreshEntity(pig);
		return pig;
	}

	private void checkPlacing() {
		compare(this.context, Features.BOATS, "where a boat is placed that the player aims 0.3 blocks beside the middle of a block, and where it points", () -> {
			this.clean();
			TestSupport.teleport(this.context, this.server, this.at(-7.0, 1.0, 0.0), 0);
			// The surface of the water.
			Vec3 target = this.at(-5.0, 8.0 / 9.0, 0.3);
			this.server.runCommand(String.format(Locale.ROOT, "execute as @p at @s anchored eyes run tp @s ~ ~ ~ facing %.3f %.3f %.3f", target.x, target.y, target.z));
			CombatScenarios.holdItem(this.context, this.server, "minecraft:oak_boat");
			this.context.waitFor(client -> client.player.getMainHandItem().is(Items.OAK_BOAT));
			this.context.runOnClient(client -> client.gameMode.useItem(client.player, InteractionHand.MAIN_HAND));
			waitForServer(this.context, this.server, SETTLE_TICKS);
			return this.onServer(level -> {
				List<? extends AbstractBoat> boats = boats(level);
				check(boats.size() == 1, "there should be one boat, not " + boats.size());
				Vec3 pos = boats.getFirst().position().subtract(this.at(-5.0, 1.0, 0.0));
				return numbers(Stream.of(pos.x, pos.z), 1) + ", " + numbers(Stream.of((double) boats.getFirst().getYRot()), 0);
			});
		}, "0.0 0.0, -90", "0.0 0.3, -81");
	}

	private void checkSplashes() {
		compare(this.context, Features.BOATS, "the splashes of a boat at 0.25 and at 0.32 blocks per tick", () -> {
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			// Whatever gets into water splashes, in both versions.
			this.context.waitTicks(20);
			return this.context.computeOnClient(client -> Stream.of(0.25, 0.32).map(speed -> {
				AbstractBoat boat = (AbstractBoat) client.player.getVehicle();
				boat.setDeltaMovement(0.0, 0.0, speed);
				boat.setOldPosAndRot();
				int before = splashes(client);
				boat.tick();
				int added = splashes(client) - before;
				return added > 15 ? "many" : added == 0 ? "none" : String.valueOf(added);
			}).collect(Collectors.joining(" ")));
		}, "none many", "none none");
	}

	private static int splashes(final Minecraft client) {
		return (int) ((ParticleEngineAccessor) client.particleEngine).versionTest$getNew().stream()
				.filter(particle -> particle.getClass().getSimpleName().contains("Splash")).count();
	}

	private void checkDrawing() {
		compare(this.context, Features.BOATS, "how high above its place a boat is drawn", () -> {
			this.board(EntityTypes.OAK_BOAT, this.at(0.0, 0.9, 0.0));
			this.context.waitTicks(20);
			this.context.takeScreenshot("version-boat-" + this.context.computeOnClient(client ->
					VersionRules.client(Features.BOATS).toString()).replaceAll("[^A-Za-z0-9]", ""));
			return this.context.computeOnClient(client -> String.valueOf(drawnHeight(client, client.player.getVehicle())));
		}, "0.25", "0.375");
		this.clean();
	}

	@SuppressWarnings("unchecked")
	private static <S extends EntityRenderState> float drawnHeight(final Minecraft client, final Entity entity) {
		List<Float> heights = new ArrayList<>();
		SubmitNodeCollector recorder = (SubmitNodeCollector) Proxy.newProxyInstance(SubmitNodeCollector.class.getClassLoader(),
				new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, arguments) -> {
					if (method.getName().equals("submitModel")) {
						heights.add(new Matrix4f(((PoseStack) arguments[2]).last().pose()).m31());
					}
					return method.getReturnType() == void.class ? null : proxy;
				});
		EntityRenderer<Entity, S> renderer = (EntityRenderer<Entity, S>) client.getEntityRenderDispatcher().getRenderer(entity);
		renderer.submit(renderer.createRenderState(entity, 1.0F), new PoseStack(), recorder, new CameraRenderState());
		return heights.getFirst();
	}
}
