package com.urntt.version.client.mixin.animation;

import com.mojang.blaze3d.vertex.PoseStack;
import com.urntt.version.client.animation.FrontNames;
import com.urntt.version.client.animation.OlderNameTags;
import com.urntt.version.feature.Features;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.client.renderer.SubmitNodeCollection;
import net.minecraft.client.renderer.feature.phase.FeatureRenderPhase;
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** {@link Features#NAME_TAGS}, see {@link OlderNameTags}. */
@Mixin(SubmitNodeCollection.class)
public abstract class NameTagMixin implements FrontNames {
	@Unique
	private final SimpleFeatureRenderPhase version$frontNames = new SimpleFeatureRenderPhase();

	@Shadow
	@Final
	@Mutable
	private List<FeatureRenderPhase<?>> allPhases;

	@Override
	public SimpleFeatureRenderPhase version$frontNames() {
		return this.version$frontNames;
	}

	@Inject(method = "<init>", at = @At("RETURN"))
	private void version$addPhase(final CallbackInfo info) {
		this.allPhases = Stream.concat(this.allPhases.stream(), Stream.of(this.version$frontNames)).toList();
	}

	@Inject(method = "submitNameTag", at = @At("HEAD"), cancellable = true)
	private void version$submitOlder(final PoseStack poseStack, final @Nullable Vec3 attachment, final int offset, final Component name,
			final boolean isSeenThroughBlocks, final int light, final CameraRenderState camera, final CallbackInfo info) {
		if (attachment != null && OlderNameTags.areChosen()) {
			OlderNameTags.submit((SubmitNodeCollection) (Object) this, poseStack, attachment, offset, name, isSeenThroughBlocks, light, camera);
			info.cancel();
		}
	}
}
