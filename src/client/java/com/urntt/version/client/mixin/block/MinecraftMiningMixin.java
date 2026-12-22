package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#MINING_WHILE_USING}: vanilla keeps mining and using an item apart, as 1.8.9 did. While the attack key
 * is held it breaks the block in the crosshair and swings the arm, unless the player is using an item
 * ({@code Minecraft.continueAttack}, 1.8.9's {@code MinecraftClient.handleBlockBreaking}), and while a block is being
 * broken, the use key does nothing ({@code Minecraft.startUseItem}, 1.8.9's {@code MinecraftClient.doItemUse}). 1.7.10 had
 * neither condition ({@code Minecraft.handleMouseDown} and {@code doUse}), so a player could block, eat, or draw a bow
 * and mine at the same time, whichever came first. Clicks still do not attack while an item is in use, in all three
 * versions.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMiningMixin {
	@ModifyExpressionValue(method = "continueAttack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
	private boolean version$mineWhileUsing(final boolean usingItem) {
		return usingItem && !VersionRules.clientIs(Features.MINING_WHILE_USING, GameVersion.V1_7_10);
	}

	@ModifyExpressionValue(method = "startUseItem",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;isDestroying()Z"))
	private boolean version$useWhileMining(final boolean destroying) {
		return destroying && !VersionRules.clientIs(Features.MINING_WHILE_USING, GameVersion.V1_7_10);
	}
}
