package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.compare;
import static com.urntt.version.gametest.TestSupport.fill;
import static com.urntt.version.gametest.TestSupport.setVersion;
import static com.urntt.version.gametest.TestSupport.teleport;
import static com.urntt.version.gametest.TestSupport.waitForServer;

import com.mojang.authlib.GameProfile;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.VersionClient;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.mixin.ClientAvatarStateAccessor;
import com.urntt.version.gametest.mixin.LivingEntityInvoker;
import com.urntt.version.gametest.mixin.LivingEntityRendererAccessor;
import com.urntt.version.gametest.mixin.ParticleAccessor;
import com.urntt.version.gametest.mixin.ParticleEngineAccessor;
import com.urntt.version.gametest.mixin.ParticleGroupAccessor;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.particle.CritParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.TerrainParticle;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.core.ClientAsset;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The bits of broken blocks, the hearts of who is hurt, how bodies turn, capes, and names. */
public final class VersionLooksGameTest implements FabricClientGameTest {
	private static final BlockPos PLACE = new BlockPos(8, -20, 8);
	/** Made from both games' code by a separate program: what a player does, and where three corners of the cape are, in 1.8.9 and now. */
	private static final String CAPES = "/version-gametest/cape.txt";
	private static final double CAPE_PRECISION = 2.0E-3;
	private static final int CAPE_SITUATIONS = 14;
	private static final int CAPES_DIFFER = 10;
	private static final int CORNER_NUMBERS = 9;
	private static final int USING_ITEM = 1;
	private static final double OLDER_SIZE = 0.0267;
	private static final float STRENGTH_STEP = 16.0F;
	private static final double SIZE = 0.025;
	private static final String NORMAL = "NORMAL";
	private static final String SEE_THROUGH = "SEE_THROUGH";
	private static final String ENTITY_LIGHT = "light 1 0";
	private static final String WHITE = "ffffffff";
	private static final String FAINT = "7fffffff";
	private static final String SHADE = "3f000000";
	private static final String NOTHING = "00000000";
	/** The number of what only this test knows. */
	private static final int NO_ENTITY = 1_000_000;
	private static final double HURT = 8.0;
	private static final int DARK = LightCoordsUtil.pack(1, 0);

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			TestServerContext server = singleplayer.getServer();
			singleplayer.getConnection().waitForChunksRender();
			server.runCommand("gamerule advance_time false");
			server.runCommand("gamerule spawn_mobs false");
			server.runCommand("time set noon");
			fill(server, PLACE.offset(-6, -1, -6), PLACE.offset(6, -1, 8), "stone");
			teleport(context, server, Vec3.atBottomCenterOf(PLACE), 0.0F);
			waitForServer(context, server, 2);
			bits(context);
			hearts(context, server);
			context.runOnClient(VersionLooksGameTest::bodies);
			turning(context);
			capes(context);
			names(context, server);
			namePicture(context, server);
		}
		TestSupport.resetConfig(context);
	}

	private static List<Particle> particles(final Minecraft client) {
		ParticleEngineAccessor engine = (ParticleEngineAccessor) client.particleEngine;
		return Stream.concat(engine.versionTest$getNew().stream(), engine.versionTest$getGroups().values().stream()
				.flatMap(group -> ((ParticleGroupAccessor) group).versionTest$getParticles().stream())).toList();
	}

	// Bits of Broken Blocks

	private static void bits(final ClientGameTestContext context) {
		String cube = "64 from 0.125 0.125 0.125 to 0.875 0.875 0.875";
		bits(context, Blocks.STONE.defaultBlockState(), cube, cube);
		bits(context, Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), cube, "32 from 0.125 0.625 0.125 to 0.875 0.875 0.875");
		bits(context, Blocks.TORCH.defaultBlockState(), cube, "12 from 0.438 0.104 0.438 to 0.563 0.521 0.563");
	}

	private static void bits(final ClientGameTestContext context, final BlockState state, final String older, final String current) {
		compare(context, Features.BREAK_PARTICLES, "the bits of " + BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath(), () -> context.computeOnClient(client -> {
			client.particleEngine.clearParticles();
			client.level.addDestroyBlockEffect(PLACE, state);
			double[] least = {1.0E9, 1.0E9, 1.0E9};
			double[] most = {-1.0E9, -1.0E9, -1.0E9};
			int count = 0;
			for (Particle particle : particles(client)) {
				if (particle instanceof TerrainParticle) {
					count++;
					ParticleAccessor bit = (ParticleAccessor) particle;
					double[] place = {bit.versionTest$getX() - PLACE.getX(), bit.versionTest$getY() - PLACE.getY(), bit.versionTest$getZ() - PLACE.getZ()};
					for (int i = 0; i < place.length; i++) {
						least[i] = Math.min(least[i], place[i]);
						most[i] = Math.max(most[i], place[i]);
					}
				}
			}
			client.particleEngine.clearParticles();
			return String.format("%d from %.3f %.3f %.3f to %.3f %.3f %.3f", count, least[0], least[1], least[2], most[0], most[1], most[2]);
		}), older, current);
	}

	// Hearts of Who Is Hurt

	private static void hearts(final ClientGameTestContext context, final TestServerContext server) {
		compare(context, Features.DAMAGE_HEARTS, "the hearts after a hit of 8", () -> {
			context.runOnClient(client -> client.particleEngine.clearParticles());
			int id = server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
				Pig pig = EntityTypes.PIG.create(player.level(), EntitySpawnReason.COMMAND);
				pig.setPos(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 2.5);
				pig.setNoAi(true);
				player.level().addFreshEntity(pig);
				return pig.getId();
			});
			context.waitFor(client -> client.level.getEntity(id) != null);
			// Long enough for a full hit.
			waitForServer(context, server, 25);
			float left = server.computeOnServer(minecraft -> {
				ServerPlayer player = minecraft.getPlayerList().getPlayers().getFirst();
				Pig pig = (Pig) player.level().getEntity(id);
				double before = player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE);
				player.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(HURT);
				player.attack(pig);
				player.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(before);
				return pig.getHealth();
			});
			check(left == 2.0F, "the pig should have lost 8 of its health, but has " + left);
			waitForServer(context, server, 2);
			long count = context.computeOnClient(client -> particles(client).stream().filter(CritParticle.class::isInstance).count());
			server.runOnServer(minecraft -> minecraft.getPlayerList().getPlayers().getFirst().level().getEntity(id).discard());
			waitForServer(context, server, 2);
			return String.valueOf(count);
		}, "0", "4");
	}

	// Turning Bodies

	/** What the body does by itself, tick for tick, while the head points somewhere. */
	private static void bodies(final Minecraft client) {
		body(client, "stands with the head at 60", 60.0F, 0.0, 0.0, false, new double[] {12.0, 12.0, 12.0}, new double[] {10.0, 10.0, 10.0});
		body(client, "stands with the head at 170", 170.0F, 0.0, 0.0, false, new double[] {110.0, 122.0, 122.0}, new double[] {120.0, 120.0, 120.0});
		body(client, "stands with the head at -100", -100.0F, 0.0, 0.0, false, new double[] {-40.0, -52.0, -52.0}, new double[] {-50.0, -50.0, -50.0});
		body(client, "walks sideways", 0.0F, -0.1, 0.0, false, new double[] {27.0, 45.9, 47.304}, new double[] {27.0, 45.9, 50.0});
		body(client, "walks backwards", 0.0F, 0.0, -0.1, false, new double[] {-43.2, -60.0, -60.0}, new double[] {0.0, 0.0, 0.0});
		body(client, "walks backwards to the side", 0.0F, -0.1, -0.1, false, new double[] {40.5, 55.08, 60.0}, new double[] {-13.5, -22.95, -29.565});
		body(client, "blocks with the head at 60", 60.0F, 0.0, 0.0, true, new double[] {12.0, 12.0, 12.0}, new double[] {45.0, 45.0, 45.0});
	}

	/** @param x how far they go in each tick, as {@code z} */
	private static void body(final Minecraft client, final String what, final float head, final double x, final double z, final boolean isBlocking,
			final double[] older, final double[] current) {
		for (GameVersion version : new GameVersion[] {GameVersion.V1_8_9, GameVersion.CURRENT}) {
			VersionClient.config().setVersion(Features.BODY_TURN, version);
			RemotePlayer player = new RemotePlayer(client.level, new GameProfile(new UUID(0L, 2L), "Turning"));
			player.setPos(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 3.5);
			player.setYRot(0.0F);
			player.setOldPosAndRot();
			if (isBlocking) {
				player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SHIELD));
				((LivingEntityInvoker) player).versionTest$setFlag(USING_ITEM, true);
				player.startUsingItem(InteractionHand.MAIN_HAND);
				for (int tick = 0; tick < 10; tick++) {
					player.tick();
				}
				check(player.isBlocking() && player.yBodyRot == 0.0F, "the player should block, and face the front");
			}
			player.setYRot(head);
			double[] expected = version == GameVersion.CURRENT ? current : older;
			double[] found = new double[expected.length];
			for (int tick = 0; tick < expected.length; tick++) {
				player.setOldPosAndRot();
				player.xo = player.getX() - x;
				player.zo = player.getZ() - z;
				player.tick();
				found[tick] = player.yBodyRot;
			}
			LOGGER.info("The body of someone who {} turns to {} in {}", what, Arrays.toString(found), version.id());
			for (int tick = 0; tick < expected.length; tick++) {
				check(Math.abs(found[tick] - expected[tick]) < 0.01, "the body of someone who " + what + " should turn to " + Arrays.toString(expected) + " in "
						+ version.id() + ", but turned to " + Arrays.toString(found));
			}
		}
		VersionClient.config().setVersion(Features.BODY_TURN, GameVersion.CURRENT);
	}

	/** The same with the player of the game. */
	private static void turning(final ClientGameTestContext context) {
		compare(context, Features.BODY_TURN, "the angle of the player's body after turning the head by 170 degrees", () -> {
			context.runOnClient(client -> {
				client.player.setYRot(0.0F);
				client.player.yBodyRot = 0.0F;
			});
			context.waitTicks(2);
			context.runOnClient(client -> client.player.setYRot(170.0F));
			context.waitTicks(10);
			float body = context.computeOnClient(client -> client.player.yBodyRot);
			return String.format("%.2f", body);
		}, "122.00", "120.00");
		context.runOnClient(client -> client.player.setYRot(0.0F));
		context.waitTicks(2);
	}

	// Capes

	private static void capes(final ClientGameTestContext context) {
		int situations = 0;
		int differing = 0;
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(VersionLooksGameTest.class.getResourceAsStream(CAPES), StandardCharsets.UTF_8))) {
			for (String line : (Iterable<String>) lines.lines()::iterator) {
				String[] parts = line.split(" ");
				double[] numbers = Arrays.stream(parts).skip(1).mapToDouble(Double::parseDouble).toArray();
				double[] older = Arrays.copyOfRange(numbers, numbers.length - 2 * CORNER_NUMBERS, numbers.length - CORNER_NUMBERS);
				double[] current = Arrays.copyOfRange(numbers, numbers.length - CORNER_NUMBERS, numbers.length);
				check(cape(context, parts[0], numbers, GameVersion.V1_8_9, older) & cape(context, parts[0], numbers, GameVersion.CURRENT, current),
						"the cape of someone " + parts[0] + " should be where the game has it");
				situations++;
				differing += off(older, current) > CAPE_PRECISION ? 1 : 0;
			}
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		check(situations == CAPE_SITUATIONS && differing == CAPES_DIFFER, "the cape should differ in " + CAPES_DIFFER + " situations, but does in " + differing);
	}

	/** @param numbers how far the cape is behind, the body's angle, the bobbing, the way walked, whether there is a chestplate, whether they sneak, the swing */
	private static boolean cape(final ClientGameTestContext context, final String what, final double[] numbers, final GameVersion version, final double[] expected) {
		setVersion(context, Features.CAPE, version);
		double[] found = context.computeOnClient(client -> cape(client, numbers));
		setVersion(context, Features.CAPE, GameVersion.CURRENT);
		double off = off(found, expected);
		LOGGER.info("The corners of the cape of someone {} are at {} in {}, off by {}", what, Arrays.toString(found), version.id(), off);
		return off <= CAPE_PRECISION;
	}

	private static double off(final double[] first, final double[] second) {
		double most = first.length == second.length ? 0.0 : Double.POSITIVE_INFINITY;
		for (int i = 0; i < Math.min(first.length, second.length); i++) {
			most = Math.max(most, Math.abs(first[i] - second[i]));
		}
		return most;
	}

	private static double[] cape(final Minecraft client, final double[] numbers) {
		RemotePlayer player = new RemotePlayer(client.level, new GameProfile(new UUID(0L, 3L), "Cape"));
		player.setId(NO_ENTITY);
		player.setPos(3.0, 50.0, 4.0);
		player.setOldPosAndRot();
		ClientAvatarStateAccessor state = (ClientAvatarStateAccessor) player.avatarState();
		state.versionTest$setCapeX(player.getX() + numbers[0]);
		state.versionTest$setCapeY(player.getY() + numbers[1]);
		state.versionTest$setCapeZ(player.getZ() + numbers[2]);
		player.yBodyRot = (float) numbers[3];
		player.yBodyRotO = player.yBodyRot;
		state.versionTest$setBob((float) numbers[4]);
		state.versionTest$setWalked((float) numbers[5]);
		if (numbers[6] == 1.0) {
			player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
		}
		if (numbers[7] == 1.0) {
			player.setPose(Pose.CROUCHING);
		}
		return cape(client, player, (float) numbers[8]);
	}

	@SuppressWarnings("unchecked")
	private static double[] cape(final Minecraft client, final RemotePlayer player, final float swing) {
		EntityRenderer<RemotePlayer, AvatarRenderState> renderer = (EntityRenderer<RemotePlayer, AvatarRenderState>) client.getEntityRenderDispatcher()
				.<RemotePlayer>getRenderer(player);
		AvatarRenderState state = renderer.createRenderState(player, 1.0F);
		ClientAsset.Texture picture = new ClientAsset.ResourceTexture(Identifier.withDefaultNamespace("entity/creeper/creeper"));
		state.skin = PlayerSkin.insecure(state.skin.body(), picture, null, state.skin.model());
		state.showCape = true;
		state.swingAnimation = swing;
		state.currentSwing = new LivingEntity.SwingDescription(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, SwingAnimation.DEFAULT.duration());
		CapeLayer layer = ((LivingEntityRendererAccessor) renderer).versionTest$getLayers().stream().filter(CapeLayer.class::isInstance).map(CapeLayer.class::cast)
				.findFirst().orElseThrow();
		List<Double> corners = new ArrayList<>();
		SubmitNodeCollector collector = (SubmitNodeCollector) Proxy.newProxyInstance(VersionLooksGameTest.class.getClassLoader(),
				new Class<?>[] {SubmitNodeCollector.class}, (proxy, method, arguments) -> {
					if (method.getName().equals("submitModel") && arguments[0] instanceof PlayerCapeModel model) {
						model.setupAnim((AvatarRenderState) arguments[1]);
						model.root().visit((PoseStack) arguments[2], (pose, path, index, cube) -> {
							if (path.endsWith("/cape")) {
								addCorner(corners, pose.pose(), cube.minX, cube.minY, cube.maxZ);
								addCorner(corners, pose.pose(), cube.maxX, cube.maxY, cube.maxZ);
								addCorner(corners, pose.pose(), cube.minX, cube.maxY, cube.minZ);
							}
						});
					}
					return null;
				});
		layer.submit(new PoseStack(), collector, DARK, state, 0.0F, 0.0F);
		return corners.stream().mapToDouble(Double::doubleValue).toArray();
	}

	private static void addCorner(final List<Double> corners, final Matrix4f pose, final float x, final float y, final float z) {
		Vector3f corner = pose.transformPosition(new Vector3f(x / 16.0F, y / 16.0F, z / 16.0F));
		corners.addAll(List.of((double) corner.x, (double) corner.y, (double) corner.z));
	}

	// Names

	private static void names(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("scoreboard objectives add health dummy Health");
		server.runCommand("scoreboard objectives setdisplay below_name health");
		server.runCommand("scoreboard players set Pig health 5");
		waitForServer(context, server, 2);
		name(context, "a pig", client -> pig(client, false), older(1.4, 7), current(1.4, 7.0));
		name(context, "a piglet", client -> pig(client, true), older(0.725, 7), current(0.95, 7.0));
		// The score takes the place of the name, which moves up by 1.15 lines.
		name(context, "a player with a score", client -> player(client, false), older(2.3, 20) + "; " + older(2.576, 7),
				current(2.3, 20.5) + "; " + current(2.559, 7.0));
		// Players who sneak are drawn an eighth of a block lower. Their names are only a faint text that blocks hide.
		name(context, "a player who sneaks", client -> player(client, true),
				part(1.925, OLDER_SIZE, NORMAL, ENTITY_LIGHT) + plate(7) + "; " + part(1.925, OLDER_SIZE, NORMAL, ENTITY_LIGHT) + text("20ffffff", NOTHING, 7.0),
				part(1.875, SIZE, NORMAL, ENTITY_LIGHT) + text(FAINT, SHADE, 20.5) + "; " + part(2.134, SIZE, NORMAL, ENTITY_LIGHT) + text(FAINT, SHADE, 7.0));
		server.runCommand("scoreboard objectives remove health");
		waitForServer(context, server, 2);
	}

	/** A white text with the light of the entity, and through blocks a dark plate and a faint text. */
	private static String older(final double height, final int half) {
		String behind = part(height, OLDER_SIZE, SEE_THROUGH, ENTITY_LIGHT);
		return part(height, OLDER_SIZE, NORMAL, ENTITY_LIGHT) + text(WHITE, NOTHING, half) + "; " + behind + plate(half) + "; " + behind + text("20ffffff", NOTHING, half);
	}

	/** A white text that is never quite dark, and through blocks a half white one over a dark ground. */
	private static String current(final double height, final double half) {
		return part(height, SIZE, NORMAL, "light 2 2") + text(WHITE, NOTHING, half) + "; " + part(height, SIZE, SEE_THROUGH, ENTITY_LIGHT) + text(FAINT, SHADE, half);
	}

	private static String part(final double height, final double size, final String mode, final String light) {
		return String.format("%.3f high, %.4f large, %s, %s: ", height, size, mode, light);
	}

	private static String plate(final int half) {
		return "plate " + SHADE + " from -" + (half + 1) + " -1 to " + (half + 1) + " 8";
	}

	private static String text(final String color, final String ground, final double half) {
		return "text " + color + " over " + ground + " at -" + half + " 0.0";
	}

	private static Pig pig(final Minecraft client, final boolean isBaby) {
		Pig pig = EntityTypes.PIG.create(client.level, EntitySpawnReason.COMMAND);
		pig.setBaby(isBaby);
		pig.setCustomName(Component.literal("Pig"));
		pig.setCustomNameVisible(true);
		return pig;
	}

	private static RemotePlayer player(final Minecraft client, final boolean isSneaking) {
		RemotePlayer player = new RemotePlayer(client.level, new GameProfile(new UUID(0L, 4L), "Pig"));
		if (isSneaking) {
			player.setPose(Pose.CROUCHING);
			player.setShiftKeyDown(true);
		}
		return player;
	}

	private static void name(final ClientGameTestContext context, final String whose, final Function<Minecraft, Entity> maker, final String older,
			final String current) {
		compare(context, Features.NAME_TAGS, "the name of " + whose, () -> context.computeOnClient(client -> name(client, maker.apply(client))), older, current);
	}

	/** What is drawn of the names above {@code entity}, which is in the dark. */
	private static String name(final Minecraft client, final Entity entity) {
		entity.setId(NO_ENTITY);
		entity.setPos(PLACE.getX() + 0.5, PLACE.getY(), PLACE.getZ() + 3.5);
		entity.setOldPosAndRot();
		EntityRenderState state = client.getEntityRenderDispatcher().extractEntity(entity, 1.0F);
		state.lightCoords = DARK;
		SubmitNodeStorage storage = new SubmitNodeStorage();
		client.getEntityRenderDispatcher().submit(state, client.gameRenderer.gameRenderState().levelRenderState.cameraRenderState, 0.0, 0.0, 0.0, new PoseStack(), storage);
		List<String> parts = new ArrayList<>();
		Consumer<FeatureRenderPhase<?>> read = phase -> phase.sortInto((submit, isTranslucent) -> {
			if (submit instanceof TextFeatureRenderer.Submit name) {
				parts.add(describe(name));
			}
		});
		read.accept(storage.seeThrough());
		for (SubmitNodeCollection collection : storage.getSubmitsPerOrder().values()) {
			collection.allPhases().forEach(read);
		}
		return parts.stream().sorted().collect(Collectors.joining("; "));
	}

	private static String describe(final TextFeatureRenderer.Submit submit) {
		Vector3f place = submit.pose().transformPosition(new Vector3f());
		Vector3f side = submit.pose().transformDirection(new Vector3f(1.0F, 0.0F, 0.0F));
		String what = switch (submit.content()) {
			case TextFeatureRenderer.Content.StandaloneBackground plate -> String.format("plate %08x from %.0f %.0f to %.0f %.0f", plate.color(), plate.x0(), plate.y0(),
					plate.x1(), plate.y1());
			case TextFeatureRenderer.Content.Text text -> String.format("text %08x over %08x at %.1f %.1f", text.color(), text.backgroundColor(), text.x(), text.y());
			default -> submit.content().toString();
		};
		return String.format("%.3f high, %.4f large, %s, light %d %d: %s", place.y, side.length(), submit.displayMode(), LightCoordsUtil.block(submit.lightCoords()),
				LightCoordsUtil.sky(submit.lightCoords()), what);
	}

	/**
	 * How bright the brightest part of a name is, of 16, in the open and behind a black wall. In the current release, the faint
	 * text and its dark ground cover the white one a little.
	 */
	private static void namePicture(final ClientGameTestContext context, final TestServerContext server) {
		fill(server, PLACE.offset(-6, 0, 7), PLACE.offset(6, 5, 7), "black_concrete");
		fill(server, PLACE.offset(-4, 0, 4), PLACE.offset(-1, 4, 4), "black_concrete");
		server.runCommand("summon pig " + (PLACE.getX() + 2.5) + " " + PLACE.getY() + " " + (PLACE.getZ() + 5.5) + " {NoAI:1b,Tags:[\"name\"],CustomName:\"IIIII\",CustomNameVisible:1b}");
		server.runCommand("summon pig " + (PLACE.getX() - 1.5) + " " + PLACE.getY() + " " + (PLACE.getZ() + 5.5) + " {NoAI:1b,Tags:[\"name\"],CustomName:\"IIIII\",CustomNameVisible:1b}");
		waitForServer(context, server, 5);
		compare(context, Features.NAME_TAGS, "how bright names in the open and behind a wall are", () -> brightness(context), "16 2", "14 8");
		server.runCommand("kill @e[tag=name]");
	}

	private static String brightness(final ClientGameTestContext context) {
		context.waitTicks(3);
		int[][] pixels = context.computeOnClient(client -> new int[][] {VisualScenarios.pixel(client, new Vec3(PLACE.getX() + 2.5, PLACE.getY() + 1.3, PLACE.getZ() + 5.5)),
				VisualScenarios.pixel(client, new Vec3(PLACE.getX() - 1.5, PLACE.getY() + 1.3, PLACE.getZ() + 5.5))});
		Path path = context.takeScreenshot("version-names");
		try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
			return Math.round(brightest(image, pixels[0]) / STRENGTH_STEP) + " " + Math.round(brightest(image, pixels[1]) / STRENGTH_STEP);
		} catch (IOException e) {
			throw new AssertionError("could not read the screenshot " + path, e);
		}
	}

	private static int brightest(final NativeImage image, final int[] middle) {
		int brightest = 0;
		for (int x = -8; x <= 8; x++) {
			for (int y = -12; y <= 12; y++) {
				brightest = Math.max(brightest, ARGB.green(image.getPixel(middle[0] + x, middle[1] + y)));
			}
		}
		return brightest;
	}
}
