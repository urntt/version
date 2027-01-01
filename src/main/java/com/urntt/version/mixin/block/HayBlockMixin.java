package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.HayBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#SOFT_LANDING}: vanilla's hay bales leave a fifth of the damage of a fall. 1.8.9's were like any block. */
@Mixin(HayBlock.class)
public abstract class HayBlockMixin {
	@ModifyExpressionValue(method = "fallOn", at = @At(value = "CONSTANT", args = "floatValue=0.2"))
	private float version$damageShare(final float share, @Local(argsOnly = true) final Entity entity) {
		return VersionRules.is(Features.SOFT_LANDING, GameVersion.V1_8_9, entity) ? 1.0F : share;
	}
}
