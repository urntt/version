package com.urntt.version.client.mixin.fog;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Options;
import net.minecraft.client.renderer.state.OptionsRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#DISTANCE_FOG}: the option "Improved Fog" lets far blocks turn into the sky behind them. 1.8.9 gave them the
 * color of its fog.
 */
@Mixin(Options.class)
public abstract class OptionsMixin {
	@Inject(method = "extractRenderState", at = @At("RETURN"))
	private void version$leaveOutImprovedFog(final OptionsRenderState state, final CallbackInfo info) {
		if (VersionRules.client(Features.DISTANCE_FOG) != GameVersion.CURRENT) {
			state.improvedFog = false;
		}
	}
}
