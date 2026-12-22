package com.urntt.version.client.animation;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.feature.ItemFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.TextureTransform;
import net.minecraft.client.renderer.texture.MipmapStrategy;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.client.renderer.texture.TextureProvider2d;
import net.minecraft.client.resources.metadata.texture.TextureMetadataSection;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The shimmer of enchanted items and armor in the older versions ({@code ItemRenderer.renderEnchantmentGlint} and
 * {@code AbstractArmorLayer.renderEnchantmentGlint} in 1.8.9; {@code ItemInHandRenderer}, {@code ItemRenderer}, and
 * {@code LivingEntityRenderer} in 1.7.10): upright stripes, drawn over the item twice, at two angles that move against
 * each other. The current release draws one pattern of crossed stripes in the item's own shader, and moves it slowly.
 *
 * <p>The mod ships no textures. The current pattern is made of the old stripes and a turned copy of them, so the darkest
 * pixel of each of its columns gives the old stripes back, whichever resource pack it comes from. They are tinted with
 * the old colours here, because the glint's pipeline has no tint. The strength and speed options still apply: at their
 * defaults, the glint is as bright and as fast as it was.
 */
public final class LegacyGlint {
	/** The defaults of the glint strength and glint speed options. */
	private static final float DEFAULT_STRENGTH = 0.75F;
	private static final double DEFAULT_SPEED = 0.5;

	/** The current pattern repeats the old stripes twice across its width. */
	private static final float REPEATS = 2.0F;
	/** The darkest stripe's brightness; the brightest one is white. */
	private static final float DARKEST = 24.0F / 255.0F;
	private static final float[] COLOR = {0x80 / 255.0F, 0x40 / 255.0F, 0xCC / 255.0F};
	/** How bright 1.7.10's glint and both versions' armor glint is, compared to that of 1.8.9's items. */
	private static final float DIM = 0.76F;

	private static final long FIRST_MILLIS = 3000L;
	private static final long SECOND_MILLIS = 4873L;
	private static final float FIRST_ANGLE = -50.0F;
	private static final float SECOND_ANGLE = 10.0F;
	/** The part of the stripes a sprite shows: 8 times its part of 1.8.9's texture atlas, 16 of 512 pixels. */
	private static final float ITEM_SCALE_1_8_9 = 8.0F * 16.0F / 512.0F;
	private static final float ITEM_SCALE_1_7_10 = 0.125F;
	/** In 1.7.10's screens, a pixel of the item was a 256th of the stripes, sheared instead of turned. */
	private static final float SCREEN_SCALE_1_7_10 = 16.0F / 256.0F;
	private static final float FIRST_SHEAR = 4.0F;
	private static final float SECOND_SHEAR = -1.0F;

	private static final float ARMOR_SCALE = 1.0F / 3.0F;
	private static final float ARMOR_ANGLE = 30.0F;
	/** How far the armor's two layers move per tick, in parts of the stripes before they are scaled. */
	private static final double FIRST_ARMOR_SPEED = 0.02;
	private static final double SECOND_ARMOR_SPEED = 0.08;
	private static final double MILLIS_PER_TICK = 50.0;

	private static final Look ITEM_1_8_9 = Look.item("item_1_8_9", 1, LegacyGlint::squared,
			() -> turned(FIRST_MILLIS, 1.0F, FIRST_ANGLE, ITEM_SCALE_1_8_9),
			() -> turned(SECOND_MILLIS, -1.0F, SECOND_ANGLE, ITEM_SCALE_1_8_9));
	private static final Look ITEM_1_7_10 = Look.item("item_1_7_10", 1, brightness -> squared(DIM * brightness),
			() -> mirrored(turned(FIRST_MILLIS, 1.0F, FIRST_ANGLE, ITEM_SCALE_1_7_10)),
			() -> mirrored(turned(SECOND_MILLIS, -1.0F, SECOND_ANGLE, ITEM_SCALE_1_7_10)));
	/** 1.7.10's screens added the stripes themselves, not their square, so two draws share the brightness. */
	private static final int SCREEN_DRAWS = 2;
	private static final Look SCREEN_1_7_10 = Look.item("screen_1_7_10", SCREEN_DRAWS,
			brightness -> squared(Mth.sqrt(brightness / SCREEN_DRAWS)),
			() -> sheared(FIRST_MILLIS, FIRST_SHEAR), () -> sheared(SECOND_MILLIS, SECOND_SHEAR));
	private static final Look ARMOR = new Look("armor", 1, brightness -> squared(DIM * brightness),
			LayeringTransform.VIEW_OFFSET_Z_LAYERING, () -> armor(ARMOR_ANGLE, FIRST_ARMOR_SPEED),
			() -> armor(-ARMOR_ANGLE, SECOND_ARMOR_SPEED));

	private LegacyGlint() {
	}

	/** Whether an older version's glint is drawn over this item instead of the current one. */
	public static boolean replaces(final ItemFeatureRenderer.Submit item) {
		return item.foilType() != ItemStackRenderState.FoilType.NONE && item.outlineColor() == 0 && look(item) != null
				&& !hidesDepth(item.quads());
	}

	/** Whether an older version's glint is drawn over armor instead of the current one. */
	public static boolean replacesArmor() {
		return VersionRules.client(Features.GLINT) != GameVersion.CURRENT;
	}

	/** The armor glint's layers, in the order they are drawn over the armor. */
	public static List<RenderType> armorLayers() {
		return ARMOR.layers;
	}

	/**
	 * Draws the glint over the item's quads, which must already have been drawn: the glint only covers pixels at exactly
	 * their depth.
	 */
	public static void add(final ItemFeatureRenderer.Submit item, final Function<RenderType, VertexConsumer> buffers) {
		Look look = look(item);
		for (RenderType layer : look.layers) {
			VertexConsumer buffer = buffers.apply(layer);
			for (int draw = 0; draw < look.draws; draw++) {
				for (BakedQuad quad : item.quads()) {
					addQuad(buffer, item.pose(), quad);
				}
			}
		}
	}

	/** The glint chosen for this item, or {@code null} for the current one. */
	private static @Nullable Look look(final ItemFeatureRenderer.Submit item) {
		GameVersion version = VersionRules.client(Features.GLINT);
		if (version == GameVersion.V1_8_9) {
			return ITEM_1_8_9;
		}
		if (version == GameVersion.V1_7_10) {
			return item.displayContext() == ItemDisplayContext.GUI ? SCREEN_1_7_10 : ITEM_1_7_10;
		}
		return null;
	}

	/** With improved transparency, translucent quads leave no depth for the glint to follow; they keep the current one. */
	private static boolean hidesDepth(final List<BakedQuad> quads) {
		return Minecraft.getInstance().gameRenderer.useImprovedTransparency()
				&& quads.stream().anyMatch(quad -> quad.materialInfo().itemRenderType().hasBlending());
	}

	/** Adds a quad with texture coordinates from 0 to 1 across its sprite. */
	private static void addQuad(final VertexConsumer buffer, final PoseStack.Pose pose, final BakedQuad quad) {
		TextureAtlasSprite sprite = quad.materialInfo().sprite();
		float width = sprite.getU1() - sprite.getU0();
		float height = sprite.getV1() - sprite.getV0();
		for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
			Vector3f position = pose.pose().transformPosition(quad.position(vertex), new Vector3f());
			long uv = quad.packedUV(vertex);
			buffer.addVertex(position).setUv((UVPair.unpackU(uv) - sprite.getU0()) / width,
					(UVPair.unpackV(uv) - sprite.getV0()) / height);
		}
	}

	/** The value whose square, after the default strength, is the square of {@code value}. */
	private static float squared(final float value) {
		return value / DEFAULT_STRENGTH;
	}

	private static double millis() {
		return Util.getMillis() * speed();
	}

	private static double speed() {
		return Minecraft.getInstance().gameRenderer.gameRenderState().optionsRenderState.glintSpeed / DEFAULT_SPEED;
	}

	private static float scroll(final long period) {
		return (float) (millis() % period / period);
	}

	private static Matrix4f turned(final long period, final float direction, final float angle, final float scale) {
		return new Matrix4f().scale(1.0F / REPEATS, 1.0F, 1.0F).translate(direction * scroll(period), 0.0F, 0.0F)
				.rotateZ((float) Math.toRadians(angle)).scale(scale);
	}

	/** 1.7.10 drew the glint over held items the other way around, from right to left. */
	private static Matrix4f mirrored(final Matrix4f matrix) {
		return matrix.translate(1.0F, 0.0F, 0.0F).scale(-1.0F, 1.0F, 1.0F);
	}

	private static Matrix4f sheared(final long period, final float shear) {
		return new Matrix4f().scale(1.0F / REPEATS, 1.0F, 1.0F).translate(scroll(period), 0.0F, 0.0F)
				.scale(SCREEN_SCALE_1_7_10).mul(new Matrix4f().m10(shear));
	}

	private static Matrix4f armor(final float angle, final double speed) {
		// The stripes repeat, so a whole number of them keeps the coordinates small enough for floats.
		double period = 1.0 / Math.sin(Math.toRadians(ARMOR_ANGLE)) / ARMOR_SCALE;
		float move = (float) (millis() / MILLIS_PER_TICK * speed % period);
		return new Matrix4f().scale(1.0F / REPEATS, 1.0F, 1.0F).scale(ARMOR_SCALE).rotateZ((float) Math.toRadians(angle))
				.translate(0.0F, move, 0.0F);
	}

	/** A glint: two layers of the tinted stripes, each with its own movement. */
	private static final class Look {
		private final List<RenderType> layers;
		private final int draws;

		private Look(final String name, final int draws, final Function<Float, Float> brightness,
				final LayeringTransform layering, final Supplier<Matrix4f> first, final Supplier<Matrix4f> second) {
			Identifier texture = Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "glint/" + name);
			Minecraft.getInstance().getTextureManager().registerProvider(texture, new Stripes(brightness));
			this.layers = List.of(layer(name + "_first", texture, layering, first),
					layer(name + "_second", texture, layering, second));
			this.draws = draws;
		}

		private static Look item(final String name, final int draws, final Function<Float, Float> brightness,
				final Supplier<Matrix4f> first, final Supplier<Matrix4f> second) {
			return new Look(name, draws, brightness, LayeringTransform.NO_LAYERING, first, second);
		}

		private static RenderType layer(final String name, final Identifier texture, final LayeringTransform layering,
				final Supplier<Matrix4f> movement) {
			return RenderType.create("version_glint_" + name, RenderSetup.nonOitBuilder(RenderPipelines.GLINT)
					.withTexture("Sampler0", texture).setTextureTransform(new TextureTransform("version_glint_" + name, movement))
					.setLayeringTransform(layering).withForcedSolidModelPhase().createRenderSetup());
		}
	}

	/** The old stripes, taken from the current pattern and tinted, for every time the resources are loaded. */
	private static final class Stripes extends TextureProvider2d {
		private final Function<Float, Float> brightness;

		private Stripes(final Function<Float, Float> brightness) {
			this.brightness = brightness;
		}

		@Override
		public TextureContents prepareState(final ResourceManager resourceManager, final Identifier identifier) throws IOException {
			try (TextureContents pattern = TextureContents.load(resourceManager, ItemFeatureRenderer.ENCHANTED_GLINT_ITEM)) {
				float[] stripes = stripes(pattern.image());
				NativeImage image = new NativeImage(stripes.length, 1, false);
				for (int x = 0; x < stripes.length; x++) {
					image.setPixel(x, 0, ARGB.colorFromFloat(1.0F, this.channel(stripes[x], 0), this.channel(stripes[x], 1),
							this.channel(stripes[x], 2)));
				}
				return new TextureContents(image, new TextureMetadataSection(true, false, MipmapStrategy.AUTO,
						TextureMetadataSection.DEFAULT_ALPHA_CUTOFF_BIAS));
			}
		}

		private float channel(final float stripe, final int channel) {
			return Math.min(this.brightness.apply(stripe * COLOR[channel]), 1.0F);
		}

		private static float[] stripes(final NativeImage pattern) {
			float[] stripes = new float[pattern.getWidth()];
			float darkest = 1.0F;
			float brightest = 0.0F;
			for (int x = 0; x < stripes.length; x++) {
				stripes[x] = 1.0F;
				for (int y = 0; y < pattern.getHeight(); y++) {
					int pixel = pattern.getPixel(x, y);
					int value = Math.max(ARGB.red(pixel), Math.max(ARGB.green(pixel), ARGB.blue(pixel)));
					stripes[x] = Math.min(stripes[x], value / 255.0F);
				}
				darkest = Math.min(darkest, stripes[x]);
				brightest = Math.max(brightest, stripes[x]);
			}
			for (int x = 0; x < stripes.length && brightest > darkest; x++) {
				stripes[x] = Mth.map(stripes[x], darkest, brightest, DARKEST, 1.0F);
			}
			return stripes;
		}
	}
}
