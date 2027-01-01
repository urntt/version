package com.urntt.version.client.mixin.particle;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BREAK_PARTICLES}: every broken block of 1.8.9 fell apart as a full cube, into 64 bits. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelBreakMixin {
	@ModifyExpressionValue(method = "addDestroyBlockEffect", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/state/BlockState;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
	private VoxelShape version$breakCube(final VoxelShape shape) {
		return VersionRules.client(Features.BREAK_PARTICLES) == GameVersion.CURRENT ? shape : Shapes.block();
	}
}
