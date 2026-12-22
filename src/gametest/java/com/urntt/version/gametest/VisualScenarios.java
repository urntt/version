package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.teleport;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.entity.state.FishingHookRenderState;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Scenes for the features that change how things look, measured on the screen or from what the game is about to draw. */
public final class VisualScenarios {
	private static final float EAST = -90.0F;
	private static final String TAG = "version_visual";
	/** The moments the glint is looked at, in milliseconds of its default speed: spread over every layer's period. */
	static final long[] MOMENTS = {0, 2109, 4219, 6328, 8438, 10547, 12656, 14766};
	private static final double DEFAULT_GLINT_STRENGTH = 0.75;
	/** The points of the block's face that are read, from its upper left corner, clear of the crosshair in its middle. */
	private static final int GRID = 14;
	private static final double FACE_LEFT = 0.2;
	private static final double FACE_TOP = 0.1;
	private static final double FACE_WIDTH = 0.6;
	private static final double FACE_HEIGHT = 0.3;
	/** How far from its middle a mob's or a slot's area is read, in pixels. */
	private static final int AREA = 4;
	/** Long enough for the mob to stay hurt during the test. */
	private static final int HURT = 10_000;

	/** The moment the glint is stopped at, or null while it moves. Only the client's thread uses it. */
	private static @Nullable Long stoppedClock;

	private VisualScenarios() {
	}

	/**
	 * A black block, an armor stand in black armor, and the block in the first hotbar slot, all enchanted, and a pig, in
	 * front of the player, who looks east.
	 */
	record Scene(Vec3 face, Vec3 armor, Vec3 pig, int pigId) {
	}

	static Scene summonScene(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		teleport(context, server, Vec3.atBottomCenterOf(base), EAST);
		Vec3 eyes = context.computeOnClient(client -> client.player.getEyePosition());
		Vec3 block = eyes.add(2.2, 0.0, 0.0);
		Vec3 stand = Vec3.atBottomCenterOf(base).add(3.2, 0.0, 1.8);
		Vec3 pig = Vec3.atBottomCenterOf(base).add(3.2, 0.0, -1.8);
		String glint = "components:{\"minecraft:enchantment_glint_override\":1b}";
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:item_display %.3f %.3f %.3f {Tags:[\"%s\"],"
				+ "item:{id:\"minecraft:black_concrete\",%s}}", block.x(), block.y(), block.z(), TAG, glint));
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:armor_stand %.3f %.3f %.3f {Tags:[\"%s\"],"
				+ "NoGravity:1b,Rotation:[90.0f,0.0f],equipment:{chest:{id:\"minecraft:netherite_chestplate\",%s}}}", stand.x(),
				stand.y(), stand.z(), TAG, glint));
		server.runCommand(String.format(Locale.ROOT, "summon minecraft:pig %.3f %.3f %.3f {Tags:[\"%s\"],NoAI:1b,NoGravity:1b,"
				+ "Rotation:[0.0f,0.0f]}", pig.x(), pig.y(), pig.z(), TAG));
		server.runCommand("item replace entity @p hotbar.0 with minecraft:black_concrete[minecraft:enchantment_glint_override=true]");
		context.waitFor(client -> !client.player.getInventory().getItem(0).isEmpty()
				&& client.level.getEntities(client.player, client.player.getBoundingBox().inflate(6.0)).size() >= 3);
		// The block is only in the slot, so that it does not cover the scene from the hand.
		context.runOnClient(client -> client.player.getInventory().setSelectedSlot(1));
		context.waitTicks(20);
		int pigId = context.computeOnClient(client -> client.level.getEntitiesOfClass(LivingEntity.class,
				client.player.getBoundingBox().inflate(6.0), entity -> entity.getType() == EntityTypes.PIG)
				.getFirst().getId());
		return new Scene(block.add(-0.5, 0.0, 0.0), stand.add(-0.2, 1.25, 0.0), pig.add(0.0, 0.6, 0.0), pigId);
	}

	static void removeScene(final ClientGameTestContext context, final TestServerContext server) {
		server.runCommand("kill @e[tag=" + TAG + "]");
		server.runCommand("clear @p");
		context.runOnClient(client -> {
			client.options.glintStrength().set(DEFAULT_GLINT_STRENGTH);
			client.player.getInventory().setSelectedSlot(0);
		});
		context.waitFor(client -> client.player.getInventory().isEmpty());
	}

	/**
	 * How blue the glint makes things, from 0 to 1.
	 *
	 * @param face the block's face at the points of a grid, row by row
	 * @param slot the average of the item in the hotbar
	 * @param armor the average of the chestplate
	 */
	record Glint(double[] face, double slot, double armor) {
		double average() {
			double sum = 0.0;
			for (double value : this.face) {
				sum += value;
			}
			return sum / this.face.length;
		}

		Glint minus(final Glint other) {
			double[] difference = new double[this.face.length];
			for (int index = 0; index < difference.length; index++) {
				difference[index] = this.face[index] - other.face[index];
			}
			return new Glint(difference, this.slot - other.slot, this.armor - other.armor);
		}
	}

	/** The scene without any glint. */
	static Glint withoutGlint(final ClientGameTestContext context, final Scene scene) {
		context.runOnClient(client -> client.options.glintStrength().set(0.0));
		Glint plain = glint(context, scene, "version-glint-none");
		context.runOnClient(client -> client.options.glintStrength().set(DEFAULT_GLINT_STRENGTH));
		return plain;
	}

	/** The scene when the glint, at its default speed, has run for {@code millis}. */
	static Glint glintAt(final ClientGameTestContext context, final Scene scene, final long millis, final String name) {
		context.runOnClient(client -> stoppedClock = millis);
		Glint glint = glint(context, scene, name);
		context.runOnClient(client -> stoppedClock = null);
		return glint;
	}

	private static Glint glint(final ClientGameTestContext context, final Scene scene, final String name) {
		context.waitTicks(2);
		Path path = context.takeScreenshot(name);
		int[] face = new int[GRID * GRID * 2];
		context.runOnClient(client -> {
			for (int index = 0; index < GRID * GRID; index++) {
				Vec3 point = scene.face().add(0.0, 0.5 - faceV(index), faceU(index) - 0.5);
				int[] pixel = pixel(client, point);
				face[index * 2] = pixel[0];
				face[index * 2 + 1] = pixel[1];
			}
		});
		int[] armor = context.computeOnClient(client -> pixel(client, scene.armor()));
		int[] slot = context.computeOnClient(client -> {
			int scale = client.getWindow().getGuiScale();
			return new int[] {(client.getWindow().getGuiScaledWidth() / 2 - 90 + 2 + 8) * scale,
				(client.getWindow().getGuiScaledHeight() - 16 - 3 + 8) * scale};
		});
		try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
			double[] blue = new double[GRID * GRID];
			for (int index = 0; index < blue.length; index++) {
				blue[index] = ARGB.blueFloat(image.getPixel(face[index * 2], face[index * 2 + 1]));
			}
			return new Glint(blue, ARGB.blueFloat(average(image, slot)), ARGB.blueFloat(average(image, armor)));
		} catch (IOException e) {
			throw new AssertionError("could not read the screenshot " + path, e);
		}
	}

	/** The clock the glint is drawn by: the game's, or the moment {@link #glintAt} looks at. */
	public static long glintClock(final long millis) {
		return stoppedClock != null ? stoppedClock : millis;
	}

	/** How far to the right on the block's face, from 0 to 1, the point {@code index} of the grid is. */
	static double faceU(final int index) {
		return FACE_LEFT + FACE_WIDTH * (index % GRID) / (GRID - 1);
	}

	/** How far down on the block's face, from 0 to 1, the point {@code index} of the grid is. */
	static double faceV(final int index) {
		return FACE_TOP + FACE_HEIGHT * (index / GRID) / (GRID - 1);
	}

	/**
	 * The old versions' stripes, from 0 to 1 across their texture, taken from the current game's pattern: each of its
	 * columns is darkest where only the upright stripes are.
	 */
	static double[] stripes(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			try (InputStream stream = client.getResourceManager().getResourceOrThrow(ItemFeatureRenderer.ENCHANTED_GLINT_ITEM).open();
					NativeImage image = NativeImage.read(stream)) {
				// The pattern repeats after half of its width.
				double[] stripes = new double[image.getWidth() / 2];
				double lowest = 1.0;
				double highest = 0.0;
				for (int x = 0; x < stripes.length; x++) {
					stripes[x] = 1.0;
					for (int y = 0; y < image.getHeight(); y++) {
						stripes[x] = Math.min(stripes[x], ARGB.blueFloat(image.getPixel(x, y)));
					}
					lowest = Math.min(lowest, stripes[x]);
					highest = Math.max(highest, stripes[x]);
				}
				for (int x = 0; x < stripes.length; x++) {
					stripes[x] = Mth.map(stripes[x], lowest, highest, 24.0 / 255.0, 1.0);
				}
				return stripes;
			} catch (IOException e) {
				throw new AssertionError("could not read the glint's pattern", e);
			}
		});
	}

	/** How much green and how much red a mob keeps when it is hurt, compared to when it is not. */
	record Tint(double green, double red) {
	}

	static Tint hurtTint(final ClientGameTestContext context, final Scene scene, final String name) {
		int healthy = mobColor(context, scene, 0, name + "-healthy");
		int hurt = mobColor(context, scene, HURT, name);
		return new Tint(ARGB.greenFloat(hurt) / ARGB.greenFloat(healthy), ARGB.redFloat(hurt) / ARGB.redFloat(healthy));
	}

	private static int mobColor(final ClientGameTestContext context, final Scene scene, final int hurtTime, final String name) {
		context.runOnClient(client -> ((LivingEntity) client.level.getEntity(scene.pigId())).hurtTime = hurtTime);
		context.waitTicks(2);
		Path path = context.takeScreenshot(name);
		int[] middle = context.computeOnClient(client -> pixel(client, scene.pig()));
		context.runOnClient(client -> ((LivingEntity) client.level.getEntity(scene.pigId())).hurtTime = 0);
		try (InputStream stream = Files.newInputStream(path); NativeImage image = NativeImage.read(stream)) {
			return average(image, middle);
		} catch (IOException e) {
			throw new AssertionError("could not read the screenshot " + path, e);
		}
	}

	private static int average(final NativeImage image, final int[] middle) {
		double[] sum = new double[3];
		int count = 0;
		for (int x = middle[0] - AREA; x <= middle[0] + AREA; x++) {
			for (int y = middle[1] - AREA; y <= middle[1] + AREA; y++) {
				int pixel = image.getPixel(x, y);
				sum[0] += ARGB.redFloat(pixel);
				sum[1] += ARGB.greenFloat(pixel);
				sum[2] += ARGB.blueFloat(pixel);
				count++;
			}
		}
		return ARGB.colorFromFloat(1.0F, (float) (sum[0] / count), (float) (sum[1] / count), (float) (sum[2] / count));
	}

	private static int[] pixel(final Minecraft client, final Vec3 point) {
		Vec3 screen = client.gameRenderer.projectPointToScreen(point);
		int width = client.getWindow().getWidth();
		int height = client.getWindow().getHeight();
		return new int[] {(int) ((screen.x() + 1.0) / 2.0 * width), (int) ((1.0 - screen.y()) / 2.0 * height)};
	}

	/**
	 * Where a cast rod's line starts, from the player's eyes: to the right, up, and ahead of where the player looks, or, from
	 * outside, of where the body faces, which can lag behind the head.
	 */
	static Vec3 lineStart(final ClientGameTestContext context, final CameraType camera, final int fov) {
		context.runOnClient(client -> {
			client.options.setCameraType(camera);
			client.options.fov().set(fov);
		});
		context.waitTicks(2);
		return context.computeOnClient(client -> {
			Player player = client.player;
			Entity hook = player.fishing;
			check(hook != null, "the player's fishing rod should be cast");
			FishingHookRenderState state = (FishingHookRenderState) client.getEntityRenderDispatcher().extractEntity(hook, 1.0F);
			Vec3 start = state.lineOriginOffset.add(hook.getPosition(1.0F)).add(0.0, 0.25, 0.0).subtract(player.getEyePosition(1.0F));
			float facing = camera.isFirstPerson() ? player.getYRot() : player.yBodyRot;
			Vec3 turned = start.yRot(facing * Mth.DEG_TO_RAD);
			return new Vec3(-turned.x(), turned.y(), turned.z());
		});
	}

	/** What the player's right hand holds as it is drawn from outside: the name of its sprite. */
	static String shownInHand(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			ArmedEntityRenderState state = (ArmedEntityRenderState) client.getEntityRenderDispatcher().extractEntity(client.player,
					1.0F);
			return state.rightHandItemState.pickParticleMaterial(RandomSource.create(0L)).sprite().contents().name().getPath();
		});
	}

	static void castRod(final ClientGameTestContext context, final TestServerContext server, final BlockPos spot) {
		teleport(context, server, Vec3.atBottomCenterOf(spot), EAST);
		CombatScenarios.holdItem(context, server, "minecraft:fishing_rod");
		context.waitFor(client -> CombatScenarios.mainHandHeight(client) == 1.0F);
		context.getInput().pressKey(options -> options.keyUse);
		context.waitFor(client -> client.player.fishing != null && !client.player.isSwinging());
	}

	static void reelIn(final ClientGameTestContext context, final TestServerContext server) {
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		server.runCommand("clear @p");
		context.waitFor(client -> client.player.fishing == null && client.player.getInventory().isEmpty());
	}
}
