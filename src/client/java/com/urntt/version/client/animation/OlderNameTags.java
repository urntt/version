package com.urntt.version.client.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.VersionRules;
import com.urntt.version.client.light.OlderLightmap;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.TextFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * {@link Features#NAME_TAGS}: 1.8.9's names were a little larger, showed an eighth of their strength through blocks and while
 * sneaking, and got as dark as the place ({@code EntityRenderer.renderLabelIfPresent},
 * {@code LivingEntityRenderer.renderLabelIfPresent}). What is seen through blocks came first and did not cover the name where
 * nothing hides it.
 */
public final class OlderNameTags {
	private static final float SCALE = 0.02666667F;
	private static final int STRONG = 0xFFFFFFFF;
	private static final int THROUGH_BLOCKS = 0x20FFFFFF;
	private static final float BACKGROUND = 0.25F;
	private static final float BACKGROUND_HEIGHT = 8.0F;
	/** The height of a line, with a gap. */
	public static final float LINE = 9.0F * 1.15F * SCALE;
	/** How much lower the names of those who sneak are. Their height did not change. */
	private static final double SNEAKING_DROP = 0.25;

	private OlderNameTags() {
	}

	public static boolean areChosen() {
		return VersionRules.client(Features.NAME_TAGS) != GameVersion.CURRENT;
	}

	/**
	 * Moves the names of players who sneak and of children, and leaves out the score of the former, which 1.8.9 did not show
	 * then.
	 */
	public static void change(final Entity entity, final EntityRenderState state, final float partialTicks) {
		if (state.nameTagAttachment == null || !(entity instanceof LivingEntity living) || !areChosen()) {
			return;
		}
		if (living instanceof Player player && state.isDiscrete) {
			state.scoreText = null;
			Vec3 standing = player.getDimensions(Pose.STANDING).attachments().getNullable(EntityAttachment.NAME_TAG, 0, player.getYRot(partialTicks));
			Vec3 place = player.hasPose(Pose.CROUCHING) && standing != null ? standing : state.nameTagAttachment;
			state.nameTagAttachment = place.subtract(0.0, SNEAKING_DROP, 0.0);
		} else if (living.isBaby()) {
			state.nameTagAttachment = state.nameTagAttachment.subtract(0.0, living.getBbHeight() / 2.0F, 0.0);
		}
	}

	/** Draws a name in place of the current release. */
	public static void submit(final SubmitNodeCollection collection, final PoseStack poseStack, final Vec3 attachment, final int offset, final Component name,
			final boolean isSeenThroughBlocks, final int light, final CameraRenderState camera) {
		Minecraft client = Minecraft.getInstance();
		poseStack.pushPose();
		poseStack.translate(attachment.x, attachment.y + 0.5, attachment.z);
		poseStack.rotate(camera.orientation);
		poseStack.scale(SCALE, -SCALE, SCALE);
		Matrix4f pose = new Matrix4f(poseStack.last().pose());
		poseStack.popPose();
		int half = client.font.width(name) / 2;
		int background = ARGB.color(client.gameRenderer.gameRenderState().optionsRenderState.getBackgroundOpacity(BACKGROUND), 0);
		TextFeatureRenderer.Content plate = new TextFeatureRenderer.Content.StandaloneBackground(-half - 1.0F, offset - 1.0F, half + 1.0F, offset + BACKGROUND_HEIGHT,
				background);
		FormattedCharSequence text = name.getVisualOrderText();
		if (isSeenThroughBlocks) {
			// The part that is seen through blocks does not get light by itself.
			int color = ARGB.multiply(THROUGH_BLOCKS, OlderLightmap.color(light));
			collection.seeThrough.submit(new TextFeatureRenderer.Submit(pose, Font.DisplayMode.SEE_THROUGH, light, plate));
			collection.seeThrough.submit(new TextFeatureRenderer.Submit(pose, Font.DisplayMode.SEE_THROUGH, light, text(-half, offset, text, color)));
			((FrontNames) collection).version$frontNames()
					.submit(new TextFeatureRenderer.Submit(pose, Font.DisplayMode.NORMAL, light, text(-half, offset, text, STRONG)));
		} else {
			collection.nameTags.submit(new TextFeatureRenderer.Submit(pose, Font.DisplayMode.NORMAL, light, plate));
			collection.nameTags.submit(new TextFeatureRenderer.Submit(pose, Font.DisplayMode.NORMAL, light, text(-half, offset, text, THROUGH_BLOCKS)));
		}
	}

	private static TextFeatureRenderer.Content text(final int x, final int y, final FormattedCharSequence text, final int color) {
		return new TextFeatureRenderer.Content.Text(x, y, text, false, color, 0, 0);
	}
}
