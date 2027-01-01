package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#SOFT_LANDING}: vanilla's beds halve how far one has fallen. 1.8.9's were like any block. */
@Mixin(Block.class)
public abstract class BedLandingMixin {
	@ModifyExpressionValue(method = "fallOn",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getFallDistanceReduction()F"))
	private float version$fallReduction(final float reduction, @Local(argsOnly = true) final Entity entity) {
		boolean isHard = (Object) this instanceof AbstractBedBlock && VersionRules.is(Features.SOFT_LANDING, GameVersion.V1_8_9, entity);
		return isHard ? 0.0F : reduction;
	}
}
