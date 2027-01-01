package com.urntt.version.client.mixin.hud;

import com.urntt.version.client.hud.LegacyBossBar;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.entity.WitherBossRenderer;
import net.minecraft.client.renderer.entity.state.WitherRenderState;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BOSS_BARS}: the boss that is drawn last has the bar. */
@Mixin(WitherBossRenderer.class)
public abstract class WitherBossRendererMixin {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/boss/wither/WitherBoss;Lnet/minecraft/client/renderer/entity/state/WitherRenderState;F)V", at = @At("HEAD"))
	private void version$note(final WitherBoss boss, final WitherRenderState state, final float partialTicks, final CallbackInfo ci) {
		LegacyBossBar.note(boss);
	}
}
