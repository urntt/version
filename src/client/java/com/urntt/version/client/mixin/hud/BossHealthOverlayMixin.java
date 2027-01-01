package com.urntt.version.client.mixin.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.client.hud.LegacyBossBar;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#BOSS_BARS}: 1.8.9 had one bar for all bosses. */
@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;
	@Shadow
	@Final
	private Map<UUID, LerpingBossEvent> events;

	@Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
	private void version$drawOne(final GuiGraphicsExtractor graphics, final CallbackInfo ci) {
		if (VersionRules.clientIs(Features.BOSS_BARS, GameVersion.V1_8_9)) {
			LegacyBossBar.draw(graphics, this.minecraft.font, this.events.values());
			ci.cancel();
		} else {
			LegacyBossBar.forget();
		}
	}

	@Inject(method = "reset", at = @At("HEAD"))
	private void version$forget(final CallbackInfo ci) {
		LegacyBossBar.forget();
	}
}
