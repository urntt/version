package com.urntt.version.client.mixin.texture;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.client.VersionClient;
import com.urntt.version.feature.Features;
import java.util.UUID;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#MOB_TEXTURES}: players without a skin of their own are Alex or Steve in 1.8.9, by a bit of their UUID. */
@Mixin(DefaultPlayerSkin.class)
public abstract class DefaultPlayerSkinMixin {
	/** Where the list has Alex with thin arms. */
	@Unique
	private static final int ALEX = 0;
	/** Where the list has Steve with wide arms. */
	@Unique
	private static final int STEVE = 15;

	@Shadow
	@Final
	private static PlayerSkin[] DEFAULT_SKINS;

	@ModifyReturnValue(method = "get(Ljava/util/UUID;)Lnet/minecraft/world/entity/player/PlayerSkin;", at = @At("RETURN"))
	private static PlayerSkin version$steveOrAlex(final PlayerSkin skin, final UUID profileId) {
		return VersionClient.textures().isShown(Features.MOB_TEXTURES) ? DEFAULT_SKINS[(profileId.hashCode() & 1) == 1 ? ALEX : STEVE] : skin;
	}
}
