package com.urntt.version.client.mixin.combat;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.entity.SteppedInterpolationHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * {@link Features#ENTITY_LERP}: how players and mobs follow the positions the server sends. Now each position comes with
 * the steps the entity took since the last one, and the client queues and replays them. In 1.8.9
 * ({@code LivingEntity.updateTrackedPositionAndAngles} and {@code tickMovement}), a new position replaced the last one at
 * once, and the entity went straight to it from wherever it was.
 */
@Mixin(SteppedInterpolationHandler.class)
public abstract class SteppedInterpolationHandlerMixin {
	@Shadow
	public abstract void cancel();

	/**
	 * Without anything queued, the current code starts from where the entity is; and a way with a single step is covered
	 * by a third, a half, and the rest of it in three ticks, as in 1.8.9.
	 */
	@ModifyVariable(method = "startInterpolating", at = @At("HEAD"), argsOnly = true)
	private PositionPath version$straightWay(final PositionPath path) {
		if (!VersionRules.clientIs(Features.ENTITY_LERP, GameVersion.V1_8_9)) {
			return path;
		}
		this.cancel();
		return PositionPath.of(path.endPosition());
	}
}
