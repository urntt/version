package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityAttachments;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A player's box and eye height while sneaking ({@link Features#SNEAK_BOX}, {@link Features#SNEAK_EYE}). Vanilla gives
 * the {@code CROUCHING} pose a box of 0.6 x 1.5 with an eye height of 1.27 ({@code Avatar.POSES}). 1.8.9 had no poses:
 * the player was always 0.6 x 1.8, and sneaking only lowered the eyes from 1.62 by 0.08
 * ({@code PlayerEntity.getStandingEyeHeight}). In 1.7.10 the client's player did the same
 * ({@code InputClientPlayerEntity.mobTick}), but the server never learned it and kept the eyes at 1.62.
 *
 * <p>Both sides ask: the server for its own players, which decides what blocks and attacks touch, and the client for
 * every player it shows, which follows the server's suggestion. Dimensions are refreshed when the pose changes, so a
 * changed setting applies from the next time a player starts sneaking. Mannequins, the other avatars, stay vanilla.
 */
@Mixin(Avatar.class)
public abstract class AvatarMixin {
	/** 1.8.9's height for every pose but sleeping. */
	@Unique
	private static final float HEIGHT_1_8_9 = 1.8F;
	/** 1.8.9's eye height while sneaking. */
	@Unique
	private static final float SNEAKING_EYE_HEIGHT_1_8_9 = 1.62F - 0.08F;
	/** The eye height 1.7.10's server kept while a player was sneaking. */
	@Unique
	private static final float SERVER_EYE_HEIGHT_1_7_10 = 1.62F;

	@ModifyReturnValue(method = "getDefaultDimensions", at = @At("RETURN"))
	private EntityDimensions version$sneakingDimensions(final EntityDimensions dimensions,
			@Local(argsOnly = true) final Pose pose) {
		if (pose != Pose.CROUCHING || !((Object) this instanceof Player player) || player.level() == null) {
			return dimensions;
		}
		boolean tall = VersionRules.is(Features.SNEAK_BOX, GameVersion.V1_8_9, player);
		float eyes = switch (VersionRules.version(Features.SNEAK_EYE, player)) {
			case V1_7_10 -> player.level().isClientSide() ? SNEAKING_EYE_HEIGHT_1_8_9 : SERVER_EYE_HEIGHT_1_7_10;
			case V1_8_9 -> SNEAKING_EYE_HEIGHT_1_8_9;
			case CURRENT -> dimensions.eyeHeight();
		};
		if (!tall && eyes == dimensions.eyeHeight()) {
			return dimensions;
		}
		// Built like vanilla's crouching dimensions, so that the attachments without an explicit position (such as the
		// name tag) follow the height.
		return EntityDimensions.scalable(dimensions.width(), tall ? HEIGHT_1_8_9 : dimensions.height())
				.withEyeHeight(eyes)
				.withAttachments(EntityAttachments.builder().attach(EntityAttachment.VEHICLE, Avatar.DEFAULT_VEHICLE_ATTACHMENT));
	}
}
