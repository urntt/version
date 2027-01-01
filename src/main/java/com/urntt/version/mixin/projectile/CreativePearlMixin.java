package com.urntt.version.mixin.projectile;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link Features#PEARL_COOLDOWN}: 1.8.9 ({@code EnderPearlItem.startUsing}) did not let creative players throw pearls. */
@Mixin(EnderpearlItem.class)
public abstract class CreativePearlMixin {
	@Inject(method = "use", at = @At("HEAD"), cancellable = true)
	private void version$keepPearl(final Level level, final Player player, final InteractionHand hand,
			final CallbackInfoReturnable<InteractionResult> cir) {
		if (player.hasInfiniteMaterials() && VersionRules.is(Features.PEARL_COOLDOWN, GameVersion.V1_8_9, player)) {
			cir.setReturnValue(InteractionResult.PASS);
		}
	}
}
