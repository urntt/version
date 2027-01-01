package com.urntt.version.client.mixin.animation;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.urntt.version.client.animation.FrontNames;
import com.urntt.version.feature.Features;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** {@link Features#NAME_TAGS}: the names that a frame draws after what is seen through blocks. */
@Mixin(FeatureRenderDispatcher.PreparedFrame.class)
public abstract class FrontNamesFrameMixin implements FrontNames.Frame {
	@Shadow
	private @Nullable FeatureFrameContext context;
	@Shadow
	private @Nullable SubmitNodeStorage submitNodeStorage;
	@Shadow
	@Final
	private Map<FeatureRenderPhase<?>, List<?>> groupsByPhase;

	@Shadow
	private void executePhase(final FeatureRenderPhase<?> phase, final FeatureFrameContext frameContext, final RenderPass renderPass) {
		throw new AssertionError();
	}

	@Override
	public boolean version$hasFrontNames() {
		if (this.submitNodeStorage != null) {
			for (SubmitNodeCollection collection : this.submitNodeStorage.getSubmitsPerOrder().values()) {
				if (!this.groupsByPhase.getOrDefault(((FrontNames) collection).version$frontNames(), List.of()).isEmpty()) {
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public void version$executeFrontNames(final RenderPass renderPass) {
		if (this.submitNodeStorage != null && this.context != null) {
			for (SubmitNodeCollection collection : this.submitNodeStorage.getSubmitsPerOrder().values()) {
				this.executePhase(((FrontNames) collection).version$frontNames(), this.context, renderPass);
			}
		}
	}
}
