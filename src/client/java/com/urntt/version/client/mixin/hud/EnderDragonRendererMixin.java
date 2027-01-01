package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacyBossBar;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BOSS_BARS}: the boss that is drawn last has the bar. */
@Mixin(EnderDragonRenderer.class)
public abstract class EnderDragonRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;F)V", at = @At("HEAD"))
	private void version$note(final EnderDragon boss, final EnderDragonRenderState state, final float partialTicks, final CallbackInfo ci) {
		LegacyBossBar.note(boss);
	}
}
