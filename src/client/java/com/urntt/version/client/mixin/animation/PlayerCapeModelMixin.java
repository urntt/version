package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerCapeModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#CAPE}: 1.8.9's capes did not follow the body when it bends or turns with a swing. Those of players who sneak
 * hung 2 pixels lower and rose by 25 degrees.
 */
@Mixin(PlayerCapeModel.class)
public abstract class PlayerCapeModelMixin extends PlayerModel {
	@Unique
	private static final float SNEAKING_DROP = 2.0F;
	@Unique
	private static final float SNEAKING_RISE = 25.0F;

	@Shadow
	@Final
	private ModelPart cape;

	private PlayerCapeModelMixin(final ModelPart root, final boolean hasSlimArms) {
		super(root, hasSlimArms);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
			target = "Lnet/minecraft/client/model/player/PlayerModel;setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V"))
	private void version$letGo(final AvatarRenderState state, final CallbackInfo info) {
		if (VersionRules.client(Features.CAPE) != GameVersion.CURRENT) {
			this.body.resetPose();
		}
	}

	/** 1.8.9 lowered the cape along itself, after it had been raised. */
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("RETURN"))
	private void version$lower(final AvatarRenderState state, final CallbackInfo info) {
		if (state.isCrouching && VersionRules.client(Features.CAPE) != GameVersion.CURRENT) {
			this.cape.offsetPos(new Quaternionf().rotationZYX(this.cape.zRot, this.cape.yRot, this.cape.xRot).transform(new Vector3f(0.0F, SNEAKING_DROP, 0.0F)));
		}
	}

	@ModifyExpressionValue(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
			at = @At(value = "CONSTANT", args = "floatValue=6.0"))
	private float version$rise(final float angle, @Local(argsOnly = true) final AvatarRenderState state) {
		return state.isCrouching && VersionRules.client(Features.CAPE) != GameVersion.CURRENT ? angle + SNEAKING_RISE : angle;
	}
}
