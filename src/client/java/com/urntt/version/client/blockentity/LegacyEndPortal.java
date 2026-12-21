package com.urntt.version.client.blockentity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Random;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.AbstractEndPortalRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 1.8.9's end portal surface ({@code EndPortalBlockEntityRenderer}, {@code class_0_1104} in its Yarn names): sixteen
 * quads on the portal's top, 0.75 above its block's bottom, each textured through OpenGL's texture coordinate
 * generation as if it lay deeper below the surface, so the texture moves with the camera's height and position.
 *
 * <p>The first layer is the end sky, as if 65 blocks below the surface, at a tenth of its brightness. The others are the
 * end portal texture, added to the colour below them, as if 16 - n blocks below for layer n, at 1 / (17 - n) of colours
 * drawn from a {@code Random} seeded with 31100. 1.8.9 generated each layer's texture coordinates from the vertex's
 * position, divided them by a coordinate proportional to the camera's height over the surface, and moved them by a
 * texture matrix: a turn by (4321 n² + 9 n) · 2 degrees, a scale, and a scroll along V once every 700 seconds of the
 * system clock. Since that division is the same at every vertex of the flat surface, the texture coordinates follow
 * from the corners alone, and this class computes them there.
 *
 * <p>1.8.9 measured from the point it unprojected from the screen's center on the near plane, 0.05 in front of its
 * camera; this measures from the same point of the current camera. Its quad faced up and was culled from below, so
 * nothing is drawn while the camera is at or below the surface.
 */
public final class LegacyEndPortal {
	/** The height of the surface above the portal block's bottom. */
	public static final float SURFACE = 0.75F;
	/** The number of layers, the first one of the sky. */
	public static final int LAYERS = 16;
	/** The sky layer, opaque, so it is drawn with solid geometry before the layers added to it. */
	public static final RenderType SKY = RenderTypes.beaconBeam(AbstractEndPortalRenderer.END_SKY_LOCATION, false);
	/** The portal layers, added to the colour below them (blend factors one and one), unlit. */
	public static final RenderType PORTAL = RenderTypes.energySwirl(AbstractEndPortalRenderer.END_PORTAL_LOCATION, 0.0F, 0.0F);

	private static final long COLOR_SEED = 31100L;
	private static final float SKY_DEPTH = 65.0F;
	private static final float SKY_BRIGHTNESS = 0.1F;
	private static final float SKY_SCALE = 0.125F;
	private static final float FIRST_PORTAL_SCALE = 0.5F;
	private static final float PORTAL_SCALE = 0.0625F;
	private static final long SCROLL_MILLIS = 700_000L;
	private static final int FULL_TURN = 360;
	/** The quad's corners on the X and Z axes, in 1.8.9's order, which faces up. */
	private static final int[] CORNER_X = {0, 0, 1, 1};
	private static final int[] CORNER_Z = {0, 1, 1, 0};
	private static final int CORNERS = CORNER_X.length;
	private static final int[] COLORS = colors();

	private LegacyEndPortal() {
	}

	/** Submits the surface of the end portal block at {@code block}, with the pose stack at the block's corner. */
	public static void submit(final BlockPos block, final CameraRenderState camera, final PoseStack poseStack,
			final SubmitNodeCollector collector) {
		Vec3 viewPoint = viewPoint(camera);
		double height = viewPoint.y() - (block.getY() + SURFACE);
		if (height <= 0.0) {
			return;
		}
		float scroll = (float) (Util.getMillis() % SCROLL_MILLIS) / SCROLL_MILLIS;
		collector.submitCustomGeometry(poseStack, SKY, (pose, buffer) -> addLayer(pose, buffer, 0, block, viewPoint, height,
				scroll));
		collector.submitCustomGeometry(poseStack, PORTAL, (pose, buffer) -> {
			for (int layer = 1; layer < LAYERS; layer++) {
				addLayer(pose, buffer, layer, block, viewPoint, height, scroll);
			}
		});
	}

	/** The point the layers are measured from: the center of the near plane. */
	public static Vec3 viewPoint(final CameraRenderState camera) {
		Vector3f forwards = camera.orientation.transform(new Vector3f(0.0F, 0.0F, -1.0F));
		return camera.pos.add(new Vec3(forwards).scale(Camera.PROJECTION_Z_NEAR));
	}

	private static void addLayer(final PoseStack.Pose pose, final VertexConsumer buffer, final int layer, final BlockPos block,
			final Vec3 viewPoint, final double height, final float scroll) {
		double depth = layer == 0 ? SKY_DEPTH : LAYERS - layer;
		double scale = layer == 0 ? SKY_SCALE : layer == 1 ? FIRST_PORTAL_SCALE : PORTAL_SCALE;
		double spread = (height + depth) / height;
		double turn = Math.toRadians(Math.floorMod((layer * layer * 4321 + layer * 9) * 2, FULL_TURN));
		double cos = Math.cos(turn);
		double sin = Math.sin(turn);
		double[] u = new double[CORNERS];
		double[] v = new double[CORNERS];
		for (int corner = 0; corner < CORNERS; corner++) {
			double s = -viewPoint.x() - (block.getX() + CORNER_X[corner] - viewPoint.x()) * spread - 0.5;
			double t = -viewPoint.z() - (block.getZ() + CORNER_Z[corner] - viewPoint.z()) * spread - 0.5;
			u[corner] = scale * (cos * s - sin * t + 0.5);
			v[corner] = scale * (sin * s + cos * t + 0.5) + scroll;
		}
		// The textures repeat, so a whole number off every corner keeps the coordinates small enough for floats.
		double uBase = Math.floor(u[0]);
		double vBase = Math.floor(v[0]);
		for (int corner = 0; corner < CORNERS; corner++) {
			buffer.addVertex(pose, CORNER_X[corner], SURFACE, CORNER_Z[corner]).setColor(COLORS[layer])
					.setUv((float) (u[corner] - uBase), (float) (v[corner] - vBase)).setOverlay(OverlayTexture.NO_OVERLAY)
					.setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
		}
	}

	/** Each layer's colour, which 1.8.9 drew from the same seed every frame, three numbers a layer. */
	private static int[] colors() {
		Random random = new Random(COLOR_SEED);
		int[] colors = new int[LAYERS];
		for (int layer = 0; layer < LAYERS; layer++) {
			float brightness = 1.0F / (LAYERS - layer + 1.0F);
			float red = (random.nextFloat() * 0.5F + 0.1F) * brightness;
			float green = (random.nextFloat() * 0.5F + 0.4F) * brightness;
			float blue = (random.nextFloat() * 0.5F + 0.5F) * brightness;
			colors[layer] = layer == 0 ? ARGB.colorFromFloat(1.0F, SKY_BRIGHTNESS, SKY_BRIGHTNESS, SKY_BRIGHTNESS)
					: ARGB.colorFromFloat(1.0F, red, green, blue);
		}
		return colors;
	}
}
