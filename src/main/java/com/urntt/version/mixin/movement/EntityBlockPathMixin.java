package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.feature.Features;
import com.urntt.version.movement.LegacyBlockPath;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#BLOCK_PATH} for players, on both sides: vanilla applies the effects of the blocks and fluids along
 * each step of the tick's movements ({@code checkInsideBlocks}). With 1.8.9's rule only the step that ends where the
 * player is gets checked, and only with the box there, as vanilla checks a player who does not move.
 */
@Mixin(Entity.class)
public abstract class EntityBlockPathMixin {
	@WrapOperation(method = "checkInsideBlocks(Ljava/util/List;Lnet/minecraft/world/entity/InsideBlockEffectApplier$StepBasedCollector;)V",
			at = @At(value = "INVOKE",
					target = "Lnet/minecraft/world/entity/Entity;checkInsideBlocks(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/InsideBlockEffectApplier$StepBasedCollector;Lit/unimi/dsi/fastutil/longs/LongSet;I)I"))
	private int version$finalBoxOnly(final Entity entity, final Vec3 from, final Vec3 to,
			final InsideBlockEffectApplier.StepBasedCollector collector, final LongSet visited, final int iterations,
			final Operation<Integer> original) {
		if (!LegacyBlockPath.appliesTo(entity)) {
			return original.call(entity, from, to, collector, visited, iterations);
		}
		if (!LegacyBlockPath.endsWhereEntityIs(entity, to)) {
			return 0;
		}
		return original.call(entity, to, to, collector, visited, iterations);
	}
}
