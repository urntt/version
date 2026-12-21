package com.urntt.version.gametest;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.urntt.version.client.blockentity.LegacyEndPortal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/** What the test-only recorders see while end portals are drawn: the vertices of their surfaces, as the GPU gets them. */
public final class PortalSurfaces {
	private static volatile @Nullable Portal portal;
	private static final ConcurrentLinkedQueue<Surface> SURFACES = new ConcurrentLinkedQueue<>();

	private PortalSurfaces() {
	}

	/**
	 * An end portal block as its renderer was handed it.
	 *
	 * @param blockPose the pose at the block's corner
	 * @param cameraPosition the camera's position
	 * @param cameraOrientation the camera's orientation
	 */
	record Portal(BlockPos block, Matrix4f blockPose, Vec3 cameraPosition, Quaternionf cameraOrientation) {
	}

	/**
	 * One vertex.
	 *
	 * @param position its position relative to the portal block's corner
	 * @param color its colour, as ARGB
	 */
	record Vertex(Vector3f position, int color, float u, float v) {
	}

	/**
	 * Geometry drawn with one of the render types of end portal surfaces.
	 *
	 * @param millis {@link Util#getMillis()} while it was drawn
	 */
	record Surface(Portal portal, RenderType renderType, List<Vertex> vertices, long millis) {
		@Override
		public String toString() {
			String type = renderType == RenderTypes.endPortal() ? "end portal" : renderType == LegacyEndPortal.SKY ? "sky layer"
					: "portal layers";
			return "Surface[" + type + ", " + vertices.size() + " vertices, the first " + vertices.getFirst() + "]";
		}
	}

	public static void portalSubmitted(final BlockPos block, final Matrix4fc blockPose, final Vec3 cameraPosition,
			final Quaternionfc cameraOrientation) {
		portal = new Portal(block.immutable(), new Matrix4f(blockPose), cameraPosition, new Quaternionf(cameraOrientation));
	}

	/** Whether geometry of {@code renderType} is an end portal's surface, in either version. */
	public static boolean records(final RenderType renderType) {
		return renderType == RenderTypes.endPortal() || renderType == LegacyEndPortal.SKY
				|| renderType == LegacyEndPortal.PORTAL;
	}

	public static void drawn(final RenderType renderType, final Recorder recorder) {
		Portal drawnPortal = portal;
		if (drawnPortal != null && !recorder.vertices.isEmpty()) {
			Matrix4f toBlock = new Matrix4f(drawnPortal.blockPose()).invert();
			List<Vertex> vertices = new ArrayList<>();
			for (Vertex vertex : recorder.vertices) {
				vertices.add(new Vertex(toBlock.transformPosition(new Vector3f(vertex.position())), vertex.color(), vertex.u(),
						vertex.v()));
			}
			SURFACES.add(new Surface(drawnPortal, renderType, List.copyOf(vertices), Util.getMillis()));
		}
	}

	static void clear() {
		SURFACES.clear();
	}

	static List<Surface> surfaces() {
		return List.copyOf(SURFACES);
	}

	/** Passes vertices on to the buffer they were meant for and keeps their position, colour, and texture coordinates. */
	public static final class Recorder implements VertexConsumer {
		private final VertexConsumer delegate;
		private final List<Vertex> vertices = new ArrayList<>();
		private Vector3f position = new Vector3f();
		private int color;
		private float u;
		private float v;
		private boolean started;

		public Recorder(final VertexConsumer delegate) {
			this.delegate = delegate;
		}

		private void finishVertex() {
			if (started) {
				vertices.add(new Vertex(position, color, u, v));
			}
		}

		/** Ends the last vertex; call once everything is drawn. */
		public void finish() {
			finishVertex();
			started = false;
		}

		@Override
		public VertexConsumer addVertex(final float x, final float y, final float z) {
			finishVertex();
			started = true;
			position = new Vector3f(x, y, z);
			color = -1;
			u = Float.NaN;
			v = Float.NaN;
			delegate.addVertex(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setColor(final int r, final int g, final int b, final int a) {
			color = a << 24 | r << 16 | g << 8 | b;
			delegate.setColor(r, g, b, a);
			return this;
		}

		@Override
		public VertexConsumer setColor(final int color) {
			this.color = color;
			delegate.setColor(color);
			return this;
		}

		@Override
		public VertexConsumer setUv(final float u, final float v) {
			this.u = u;
			this.v = v;
			delegate.setUv(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(final int u, final int v) {
			delegate.setUv1(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(final int u, final int v) {
			delegate.setUv2(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv3(final float u, final float v) {
			delegate.setUv3(u, v);
			return this;
		}

		@Override
		public VertexConsumer setNormal(final float x, final float y, final float z) {
			delegate.setNormal(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(final float width) {
			delegate.setLineWidth(width);
			return this;
		}
	}
}
