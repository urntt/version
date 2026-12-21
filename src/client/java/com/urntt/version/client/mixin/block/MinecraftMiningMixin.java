package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#MINING_WHILE_USING}: while the attack key is held, vanilla keeps breaking the block in the crosshair
 * and swings the arm, unless the player is using an item ({@code Minecraft.continueAttack}), as 1.8.9 did
 * ({@code MinecraftClient.handleBlockBreaking}). 1.7.10 had no such condition ({@code Minecraft.handleMouseDown}), so
 * a player could block, eat, or draw a bow and mine at the same time. Clicks still do not attack while an item is in
 * use, in all three versions.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMiningMixin {
	@ModifyExpressionValue(method = "continueAttack",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
	private boolean version$mineWhileUsing(final boolean usingItem) {
		return usingItem && !VersionRules.clientIs(Features.MINING_WHILE_USING, GameVersion.V1_7_10);
	}
}
