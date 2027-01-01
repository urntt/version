package com.urntt.version.client.animation;

import com.mojang.renderpearl.api.commands.RenderPass;
import com.urntt.version.feature.Features;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;

/**
 * The names that nothing hides, for {@link Features#NAME_TAGS}. 1.8.9 drew them after what is seen through blocks, where the
 * current release draws them before.
 */
public interface FrontNames {
	SimpleFeatureRenderPhase version$frontNames();

	/** All of them that a frame has. */
	interface Frame {
		boolean version$hasFrontNames();

		void version$executeFrontNames(RenderPass renderPass);
	}
}
