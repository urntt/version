package com.urntt.version.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.feature.Features;
import com.urntt.version.movement.LegacyBlockPath;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#BLOCK_PATH} on the server: before it deals fall damage for a move a client reports, vanilla goes
 * through the blocks along the move ({@code fallDamageResettingHack}) and clears the fall distance for blocks that do
 * so (cobwebs, sweet berry bushes, and climbable blocks) and portals, and marks the water the move passed through.
 * With 1.8.9's rule the blocks and portals only count in the box at the end of the move; the water along the move is
 * still marked, because {@link Features#WATER_FALL} decides what it does.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerBlockPathMixin {
	@WrapOperation(method = "fallDamageResettingHack", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/BlockGetter;forEachBlockIntersectedBetween(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/BlockGetter$BlockStepVisitor;)Z"))
	private boolean version$resetsInFinalBoxOnly(final Vec3 from, final Vec3 to, final AABB box,
			final BlockGetter.BlockStepVisitor visitor, final Operation<Boolean> original) {
		ServerPlayer player = (ServerPlayer) (Object) this;
		if (!LegacyBlockPath.appliesTo(player)) {
			return original.call(from, to, box, visitor);
		}
		LegacyBlockPath.markWaterAlong(player, from, to, box);
		return original.call(to, to, box, visitor);
	}
}
