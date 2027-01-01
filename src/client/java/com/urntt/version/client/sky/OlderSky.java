package com.urntt.version.client.sky;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * {@link Features#SKY_BELOW}: what 1.8.9 drew of the sky below the horizon ({@code WorldRenderer.renderSky}): a dark plane at
 * sea level, and for players below it black instead.
 */
public final class OlderSky {
	/** What to draw instead of the current release's, or nothing for that. */
	public static final RenderStateDataKey<Below> BELOW = RenderStateDataKey.create(() -> "version: 1.8.9's sky below the horizon");

	/** @param horizon how high the plane at sea level is above the camera */
	public record Below(float horizon, boolean isBlack) {
	}

	private static final double SEA_LEVEL = 63.0;
	/** Flat worlds of 1.8.9 had their horizon at the bottom. Theirs is now the only kind of world where the void starts to darken here. */
	private static final float FLAT_DARKNESS = 1.0F;

	/** The part of the color that stays, and what is added to it, for red and green, and for blue. */
	private static final float RED_AND_GREEN = 0.2F;
	private static final float MORE_RED_AND_GREEN = 0.04F;
	private static final float BLUE = 0.6F;
	private static final float MORE_BLUE = 0.1F;

	private static final float FROM = -384.0F;
	private static final float TO = 448.0F;
	private static final float BLACK_PLANE = -4.0F;
	/** Black right under the player, where no fog is seen. */
	private static final float BLACK_BOX = -1.0F;
	private static final int CORNERS = 4;

	private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
			.withLocation(id("pipeline/older_sky"))
			.withBindGroupLayout(BindGroupLayouts.PROJECTION)
			.withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
			.withBindGroupLayout(BindGroupLayouts.FOG)
			.withVertexShader(id("core/older_sky"))
			.withFragmentShader(id("core/older_sky"))
			.withVertexBinding(0, DefaultVertexFormat.POSITION)
			.withPrimitiveTopology(PrimitiveTopology.TRIANGLE_FAN)
			.withColorTargetState(ColorTargetState.DEFAULT)
			.withCull(false)
			.build();

	/** A plane at the camera's height, and a small one. */
	private static @Nullable GpuBuffer planes;

	private OlderSky() {
	}

	public static @Nullable Below below(final ClientLevel level, final Camera camera, final float partialTicks) {
		if (VersionRules.client(Features.SKY_BELOW) == GameVersion.CURRENT) {
			return null;
		}
		double horizon = level.getLevelData().voidDarknessOnsetRange() == FLAT_DARKNESS ? level.getMinY() : SEA_LEVEL;
		Entity viewer = camera.entity();
		double eyes = viewer == null ? camera.position().y : viewer.getEyePosition(partialTicks).y;
		return new Below((float) (horizon - camera.position().y), eyes < horizon);
	}

	public static void draw(final Below below, final Vector3fc sky, final RenderPass renderPass) {
		renderPass.pushDebugGroup(() -> "Sky below the horizon of 1.8.9");
		renderPass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE, renderPass.activeSubpass()));
		RenderSystem.bindDefaultUniforms(renderPass);
		renderPass.setVertexBuffer(0, planes().slice());
		if (below.isBlack) {
			Vector4f black = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
			drawPlane(renderPass, 0, BLACK_PLANE, black);
			drawPlane(renderPass, CORNERS, BLACK_BOX, black);
		}
		// 1.8.9 left the plane out where only its underside would be seen.
		if (below.horizon < 0.0F) {
			drawPlane(renderPass, 0, below.horizon,
					new Vector4f(sky.x() * RED_AND_GREEN + MORE_RED_AND_GREEN, sky.y() * RED_AND_GREEN + MORE_RED_AND_GREEN, sky.z() * BLUE + MORE_BLUE, 1.0F));
		}
		renderPass.popDebugGroup();
	}

	private static void drawPlane(final RenderPass renderPass, final int first, final float height, final Vector4f color) {
		Matrix4f place = RenderSystem.getModelViewMatrixCopy().translate(0.0F, height, 0.0F);
		renderPass.setUniform("DynamicTransforms", RenderSystem.getDynamicUniforms().writeTransform(place, color));
		renderPass.draw(CORNERS, 1, first, 0);
	}

	private static GpuBuffer planes() {
		if (planes == null) {
			try (ByteBufferBuilder memory = ByteBufferBuilder.exactlySized(2 * CORNERS * DefaultVertexFormat.POSITION.getVertexSize())) {
				BufferBuilder corners = new BufferBuilder(memory, PrimitiveTopology.TRIANGLE_FAN, DefaultVertexFormat.POSITION);
				addPlane(corners, FROM, TO);
				addPlane(corners, -1.0F, 1.0F);
				try (MeshData mesh = corners.buildOrThrow()) {
					planes = RenderSystem.getDevice().createBuffer(() -> "Sky below the horizon of 1.8.9", GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer());
				}
			}
		}
		return planes;
	}

	private static void addPlane(final BufferBuilder corners, final float from, final float to) {
		corners.addVertex(from, 0.0F, from);
		corners.addVertex(from, 0.0F, to);
		corners.addVertex(to, 0.0F, to);
		corners.addVertex(to, 0.0F, from);
	}

	private static Identifier id(final String path) {
		return Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, path);
	}
}
