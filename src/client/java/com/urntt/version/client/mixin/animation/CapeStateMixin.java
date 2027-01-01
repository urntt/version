package com.urntt.version.client.mixin.animation;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#CAPE}: 1.8.9's capes rose and swung without a limit, and by a hundredth more, as nobody could fly with an elytra. */
@Mixin(AvatarRenderer.class)
public abstract class CapeStateMixin {
	private static final String EXTRACT = "extractCapeState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V";
	private static final String CLAMP = "Ljava/lang/Math;clamp(FFF)F";

	@ModifyExpressionValue(method = EXTRACT, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;fallFlyingScale()F"))
	private float version$withoutElytra(final float flying) {
		return VersionRules.client(Features.CAPE) == GameVersion.CURRENT ? flying : 0.0F;
	}

	@WrapOperation(method = EXTRACT, at = @At(value = "INVOKE", target = CLAMP, ordinal = 1))
	private float version$rise(final float lean, final float least, final float most, final Operation<Float> original) {
		return VersionRules.client(Features.CAPE) == GameVersion.CURRENT ? original.call(lean, least, most) : Math.max(lean, least);
	}

	@WrapOperation(method = EXTRACT, at = @At(value = "INVOKE", target = CLAMP, ordinal = 2))
	private float version$swing(final float swing, final float least, final float most, final Operation<Float> original) {
		return VersionRules.client(Features.CAPE) == GameVersion.CURRENT ? original.call(swing, least, most) : swing;
	}
}
