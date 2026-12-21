package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.urntt.version.client.blockentity.LegacyEndPortal;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4d;
import org.joml.Quaterniond;
import org.joml.Vector2d;
import org.joml.Vector3f;
import org.joml.Vector4d;

/**
 * Measures the block entity features in a singleplayer world, each in both of its versions, through what their
 * renderers draw: where and how large a spawner draws its mob, the widths, height, and turn of a beacon's beam, and the
 * vertices of an end portal's surface from above and below.
 */
@SuppressWarnings("UnstableApiUsage")
public final class VersionBlockEntityGameTest implements FabricClientGameTest {
	private static final float TOLERANCE = 1.0E-4F;
	/** How close a far beam's width must be: the player's distance from it is a little off the block. */
	private static final float WIDTH_TOLERANCE = 0.01F;
	/** How close a beam's turn must be to the expected one, in degrees. */
	private static final float TURN_TOLERANCE = 0.05F;
	/** The zombie's largest size, its height. */
	private static final float ZOMBIE_HEIGHT = 1.95F;
	private static final int NEAR = 6;
	/** Far enough that the current beam widens, which it does beyond 96 blocks. */
	private static final int FAR = 120;
	/** Chunks to render while the beacon is watched from afar. */
	private static final int BEACON_RENDER_DISTANCE = 10;
	private static final int SKY_HEIGHT = 2048;
	/** How far down the player looks at the end portal on the ground, and up at the one overhead. */
	private static final float LOOK_DOWN = 30.0F;
	private static final float LOOK_UP = -40.0F;
	private static final int PORTAL_OVERHEAD = 3;
	/** The height of an end portal's top above its block's bottom; the current bottom is at half of it. */
	private static final float PORTAL_TOP = 0.75F;
	private static final int[] CORNER_X = {0, 0, 1, 1};
	private static final int[] CORNER_Z = {0, 1, 1, 0};
	private static final int PORTAL_LAYERS = 15;
	/** How close texture coordinates must be, up to whole numbers, which the repeating textures do not show. */
	private static final double UV_TOLERANCE = 1.0E-4;
	/** How close the scroll must be to the clock while the surface was drawn: 200 milliseconds. */
	private static final double SCROLL_TOLERANCE = 200.0 / 700_000.0;

	@Override
	public void runTest(final ClientGameTestContext context) {
		TestSupport.resetConfig(context);
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			server.runCommand("gamemode creative @a");
			BlockPos base = TestSupport.feet(context);

			checkSpawnerMob(context, server, base);
			checkBeaconBeam(context, server, base);
			checkEndPortal(context, server, base);
		}
		TestSupport.resetConfig(context);
	}

	private static void checkSpawnerMob(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		BlockPos spawner = BlockEntityScenarios.spawner(context, server, base);
		List<BlockEntityPoses.Mob> current = BlockEntityScenarios.mobs(context);
		setVersion(context, Features.SPAWNER_MOB, GameVersion.V1_8_9);
		List<BlockEntityPoses.Mob> old = BlockEntityScenarios.mobs(context);
		setVersion(context, Features.SPAWNER_MOB, GameVersion.CURRENT);
		BlockEntityScenarios.remove(server, spawner);
		LOGGER.info("A spawner's zombie, from the spawner's corner and its scale, current and 1.8.9: {} and {}",
				current.isEmpty() ? "none" : current.getLast(), old.isEmpty() ? "none" : old.getLast());
		check(!current.isEmpty() && !old.isEmpty(), "the spawner should draw its zombie");
		for (BlockEntityPoses.Mob mob : current) {
			check(Math.abs(mob.origin().y() - 0.2F) < TOLERANCE && horizontalFromCenter(mob) < TOLERANCE
					&& Math.abs(mob.scale() - 0.53125F / ZOMBIE_HEIGHT) < TOLERANCE, "the current spawner should draw its "
					+ "zombie from 0.2 above the middle of its bottom, at 0.53125 / 1.95, but " + mob);
		}
		// Tilted by 30 degrees around a point 0.4 up, then moved 0.4 down along the tilted axis.
		float height = 0.4F - 0.4F * Mth.cos(30.0F * Mth.DEG_TO_RAD);
		float sideways = 0.4F * Mth.sin(30.0F * Mth.DEG_TO_RAD);
		for (BlockEntityPoses.Mob mob : old) {
			check(Math.abs(mob.origin().y() - height) < TOLERANCE && Math.abs(horizontalFromCenter(mob) - sideways) < TOLERANCE
					&& Math.abs(mob.scale() - 0.4375F) < TOLERANCE, "1.8.9's spawner should draw its zombie from " + height
					+ " up and " + sideways + " to the side of the middle, at 0.4375, but " + mob);
		}
	}

	private static float horizontalFromCenter(final BlockEntityPoses.Mob mob) {
		return (float) Math.hypot(mob.origin().x() - 0.5F, mob.origin().z() - 0.5F);
	}

	private static void checkBeaconBeam(final ClientGameTestContext context, final TestServerContext server, final BlockPos base) {
		// The tests render 5 chunks, too few to see the beacon from where the current beam widens.
		int renderDistance = BlockEntityScenarios.setRenderDistance(context, BEACON_RENDER_DISTANCE);
		try {
			measureBeaconBeam(context, server, BlockEntityScenarios.beacon(context, server, base, NEAR));
		} finally {
			BlockEntityScenarios.setRenderDistance(context, renderDistance);
		}
	}

	private static void measureBeaconBeam(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos beacon) {
		int top = context.computeOnClient(client -> client.level.getMaxY() + 1);
		List<BlockEntityPoses.Beam> currentNear = BlockEntityScenarios.beams(context);
		BlockEntityScenarios.watchBeaconFrom(context, server, beacon, FAR);
		List<BlockEntityPoses.Beam> currentFar = BlockEntityScenarios.beams(context);
		setVersion(context, Features.BEACON_BEAM, GameVersion.V1_8_9);
		List<BlockEntityPoses.Beam> oldFar = BlockEntityScenarios.beams(context);
		BlockEntityScenarios.watchBeaconFrom(context, server, beacon, NEAR);
		List<BlockEntityPoses.Beam> oldNear = BlockEntityScenarios.beams(context);
		setVersion(context, Features.BEACON_BEAM, GameVersion.CURRENT);
		BlockEntityScenarios.remove(server, beacon);
		LOGGER.info("A beacon's beam near and {} blocks away, current: {} and {}; 1.8.9: {} and {}", FAR, last(currentNear),
				last(currentFar), last(oldNear), last(oldFar));
		check(!currentNear.isEmpty() && !currentFar.isEmpty() && !oldNear.isEmpty() && !oldFar.isEmpty(),
				"the beacon should draw its beam near and far");
		for (BlockEntityPoses.Beam beam : currentNear) {
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.25F) < TOLERANCE
					&& beam.height() == SKY_HEIGHT
					&& turnOff(beam.turn(), beam.animationTime() * 2.25F - 45.0F) < TURN_TOLERANCE, "the current beam near the "
					+ "beacon should have a glow 0.25 wide, reach 2048 up, and turn by 2.25 degrees a tick, but " + beam);
		}
		for (BlockEntityPoses.Beam beam : currentFar) {
			float widened = FAR / 96.0F;
			check(Math.abs(beam.solidRadius() - 0.2F * widened) < WIDTH_TOLERANCE
					&& Math.abs(beam.glowRadius() - 0.25F * widened) < WIDTH_TOLERANCE,
					"the current beam " + FAR + " blocks away should be " + widened + " times as wide, but " + beam);
		}
		for (BlockEntityPoses.Beam beam : oldNear) {
			double time = beam.gameTime() + Mth.frac(beam.animationTime());
			float expected = (float) Math.toDegrees((time * 0.0375) % (Math.PI / 2.0)) - 45.0F;
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.3F) < TOLERANCE
					&& beam.height() == top - (beacon.getY() + beam.beamStart()) && turnOff(beam.turn(), expected) < TURN_TOLERANCE,
					"1.8.9's beam should have a glow 0.3 wide, reach the top of the world at " + top + ", and turn by 0.0375 "
							+ "radians a tick, but " + beam + ", expected a turn of " + expected);
		}
		for (BlockEntityPoses.Beam beam : oldFar) {
			check(Math.abs(beam.solidRadius() - 0.2F) < TOLERANCE && Math.abs(beam.glowRadius() - 0.3F) < TOLERANCE,
					"1.8.9's beam far away should keep its width, but " + beam);
		}
	}

	private static void checkEndPortal(final ClientGameTestContext context, final TestServerContext server,
			final BlockPos base) {
		BlockPos ground = BlockEntityScenarios.endPortal(context, server, base, 0, LOOK_DOWN);
		List<PortalSurfaces.Surface> currentAbove = BlockEntityScenarios.portalSurfaces(context);
		setVersion(context, Features.END_PORTAL, GameVersion.V1_8_9);
		List<PortalSurfaces.Surface> oldAbove = BlockEntityScenarios.portalSurfaces(context);
		Vec3 entity = context.computeOnClient(client -> client.player.position());
		BlockEntityScenarios.removeBlock(server, ground);
		BlockPos overhead = BlockEntityScenarios.endPortal(context, server, base, PORTAL_OVERHEAD, LOOK_UP);
		List<PortalSurfaces.Surface> oldBelow = BlockEntityScenarios.portalSurfaces(context);
		setVersion(context, Features.END_PORTAL, GameVersion.CURRENT);
		List<PortalSurfaces.Surface> currentBelow = BlockEntityScenarios.portalSurfaces(context);
		BlockEntityScenarios.removeBlock(server, overhead);
		LOGGER.info("An end portal from above, current: {}; 1.8.9: {} and {}; from below, current: {}; 1.8.9: {} surfaces",
				lastSurface(currentAbove, RenderTypes.endPortal()), lastSurface(oldAbove, LegacyEndPortal.SKY),
				lastSurface(oldAbove, LegacyEndPortal.PORTAL), lastSurface(currentBelow, RenderTypes.endPortal()),
				oldBelow.size());
		check(!currentAbove.isEmpty() && !currentBelow.isEmpty(), "the current end portal should be drawn from above and below");
		List<PortalSurfaces.Surface> current = new ArrayList<>(currentAbove);
		current.addAll(currentBelow);
		for (PortalSurfaces.Surface surface : current) {
			check(surface.renderType() == RenderTypes.endPortal() && surface.vertices().size() == 8
					&& verticesAt(surface, PORTAL_TOP / 2.0F) == 4 && verticesAt(surface, PORTAL_TOP) == 4,
					"the current end portal should draw its bottom at 0.375 and its top at 0.75 with the end portal render "
							+ "type, but " + surface);
		}
		check(oldAbove.stream().anyMatch(surface -> surface.renderType() == LegacyEndPortal.SKY)
				&& oldAbove.stream().anyMatch(surface -> surface.renderType() == LegacyEndPortal.PORTAL)
				&& oldAbove.stream().noneMatch(surface -> surface.renderType() == RenderTypes.endPortal()),
				"1.8.9's end portal should draw its sky layer and its portal layers, but " + oldAbove);
		for (PortalSurfaces.Surface surface : oldAbove) {
			checkLegacySurface(surface, entity);
		}
		check(oldBelow.isEmpty(), "1.8.9's end portal should draw nothing from below, but " + oldBelow);
	}

	private static Object lastSurface(final List<PortalSurfaces.Surface> surfaces, final RenderType renderType) {
		return surfaces.stream().filter(surface -> surface.renderType() == renderType).reduce((first, second) -> second)
				.<Object>map(surface -> surface).orElse("none");
	}

	private static long verticesAt(final PortalSurfaces.Surface surface, final float height) {
		return surface.vertices().stream().filter(vertex -> Math.abs(vertex.position().y() - height) < TOLERANCE).count();
	}

	/**
	 * Checks a 1.8.9 surface's corners, colours, and texture coordinates, layer by layer, against
	 * {@link #legacyTexCoords}.
	 *
	 * @param entity the camera entity's position, which 1.8.9 measured the block and the camera point from
	 */
	private static void checkLegacySurface(final PortalSurfaces.Surface surface, final Vec3 entity) {
		boolean sky = surface.renderType() == LegacyEndPortal.SKY;
		int firstLayer = sky ? 0 : 1;
		int layers = sky ? 1 : PORTAL_LAYERS;
		check(surface.vertices().size() == layers * CORNER_X.length, "1.8.9's end portal should draw " + layers
				+ " quads with " + surface.renderType() + ", but " + surface);
		PortalSurfaces.Portal portal = surface.portal();
		Vector3f forwards = new Vector3f(0.0F, 0.0F, -1.0F).rotate(portal.cameraOrientation());
		Vec3 viewOffset = portal.cameraPosition().add(new Vec3(forwards).scale(Camera.PROJECTION_Z_NEAR)).subtract(entity);
		// Any view works: 1.8.9 set the eye plane under the same view it drew with.
		Matrix4d view = new Matrix4d().rotation(new Quaterniond(portal.cameraOrientation()).conjugate())
				.translate(-viewOffset.x(), -viewOffset.y(), -viewOffset.z());
		int[] colors = legacyColors();
		double scroll = Double.NaN;
		for (int index = 0; index < layers; index++) {
			int layer = firstLayer + index;
			double uWhole = Double.NaN;
			double vWhole = Double.NaN;
			for (int corner = 0; corner < CORNER_X.length; corner++) {
				PortalSurfaces.Vertex vertex = surface.vertices().get(index * CORNER_X.length + corner);
				Vector2d expected = legacyTexCoords(layer, entity, viewOffset, portal.block(), CORNER_X[corner],
						CORNER_Z[corner], view);
				double u = vertex.u() - expected.x();
				double v = vertex.v() - expected.y();
				if (Double.isNaN(scroll)) {
					scroll = v - Math.floor(v);
				}
				if (Double.isNaN(uWhole)) {
					uWhole = Math.rint(u);
					vWhole = Math.rint(v - scroll);
				}
				check(Math.abs(vertex.position().x() - CORNER_X[corner]) < TOLERANCE
						&& Math.abs(vertex.position().y() - PORTAL_TOP) < TOLERANCE
						&& Math.abs(vertex.position().z() - CORNER_Z[corner]) < TOLERANCE && vertex.color() == colors[layer]
						&& Math.abs(u - uWhole) < UV_TOLERANCE && Math.abs(v - scroll - vWhole) < UV_TOLERANCE,
						"1.8.9's end portal layer " + layer + " should have its corner " + corner + " at (" + CORNER_X[corner]
								+ ", 0.75, " + CORNER_Z[corner] + "), coloured " + Integer.toHexString(colors[layer])
								+ ", with texture coordinates " + expected + " scrolled by " + scroll + ", up to whole numbers, "
								+ "but " + vertex);
			}
		}
		double clock = (surface.millis() % 700_000L) / 700_000.0;
		double off = Math.abs(scroll - clock);
		check(Math.min(off, 1.0 - off) < SCROLL_TOLERANCE, "1.8.9's end portal should scroll by the clock, " + clock
				+ ", but scrolled by " + scroll);
	}

	/**
	 * 1.8.9's texture coordinates for a layer at a corner of the surface, at no scroll, step by step through what
	 * {@code EndPortalBlockEntityRenderer} set up: OpenGL's texture coordinate generation (S and T from the object's X and
	 * Z, R from its W, Q from an eye plane), the texture matrix, and the division by Q.
	 *
	 * @param entity the camera entity's position
	 * @param viewOffset the camera point (the center of the near plane) relative to the entity
	 * @param view any view matrix, which the eye plane cancels
	 */
	private static Vector2d legacyTexCoords(final int layer, final Vec3 entity, final Vec3 viewOffset, final BlockPos block,
			final int cornerX, final int cornerZ, final Matrix4d view) {
		// The renderer's arguments: the block relative to the entity, and the entity's position.
		double d = block.getX() - entity.x();
		double e = block.getY() - entity.y();
		double f = block.getZ() - entity.z();
		double h = entity.x();
		double j = entity.y();
		double k = entity.z();
		double l = PORTAL_TOP;
		double n = 16 - layer;
		double o = 0.0625;
		if (layer == 0) {
			n = 65.0;
			o = 0.125;
		}
		if (layer == 1) {
			o = 0.5;
		}
		double q = -(e + l);
		double r = q + viewOffset.y();
		double s = q + n + viewOffset.y();
		double t = r / s + (e + l);
		Matrix4d texGenView = new Matrix4d(view).translate(h, t, k);
		Vector4d object = new Vector4d(d + cornerX, e + l, f + cornerZ, 1.0);
		Vector4d eye = view.transform(new Vector4d(object));
		// OpenGL keeps an eye plane times the inverse of the model view matrix at the time it is set.
		Vector4d qPlane = new Matrix4d(texGenView).invert().transpose().transform(new Vector4d(0.0, 1.0, 0.0, 0.0));
		Vector4d coords = new Vector4d(object.x(), object.z(), object.w(), qPlane.dot(eye));
		// The texture matrix starts with the scroll along V, left out here.
		Matrix4d texture = new Matrix4d().scale(o).translate(0.5, 0.5, 0.0)
				.rotateZ(Math.toRadians((layer * layer * 4321 + layer * 9) * 2.0)).translate(-0.5, -0.5, 0.0)
				.translate(-h, -k, -j).translate(viewOffset.x() * n / r, viewOffset.z() * n / r, -j);
		texture.transform(coords);
		return new Vector2d(coords.x() / coords.w(), coords.y() / coords.w());
	}

	/** 1.8.9's layer colours, from a {@code Random} seeded with 31100, three numbers a layer, as bytes. */
	private static int[] legacyColors() {
		Random random = new Random(31100L);
		int[] colors = new int[16];
		for (int m = 0; m < colors.length; m++) {
			float n = 16 - m;
			float p = 1.0F / (n + 1.0F);
			if (m == 0) {
				p = 0.1F;
			}
			float v = (random.nextFloat() * 0.5F + 0.1F) * p;
			float w = (random.nextFloat() * 0.5F + 0.4F) * p;
			float x = (random.nextFloat() * 0.5F + 0.5F) * p;
			if (m == 0) {
				v = 1.0F * p;
				w = v;
				x = v;
			}
			colors[m] = 0xFF << 24 | (int) (v * 255.0F) << 16 | (int) (w * 255.0F) << 8 | (int) (x * 255.0F);
		}
		return colors;
	}

	private static Object last(final List<BlockEntityPoses.Beam> beams) {
		return beams.isEmpty() ? "none" : beams.getLast();
	}

	/** How far apart two turns of a square beam are, in degrees: a quarter turn looks the same. */
	private static float turnOff(final float turn, final float expected) {
		float difference = Math.floorMod(Math.round((turn - expected) * 1000.0F), 90_000) / 1000.0F;
		return Math.min(difference, 90.0F - difference);
	}
}
