package com.urntt.version.mixin.projectile;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#OPEN_WATER}: the loot table only has treasure for bobbers that say they are in open water. In 1.8.9 all were. */
@Mixin(FishingHook.class)
public abstract class OpenWaterMixin {
	@ModifyReturnValue(method = "isOpenWaterFishing", at = @At("RETURN"))
	private boolean version$findTreasure(final boolean isOpen) {
		return isOpen || VersionRules.is(Features.OPEN_WATER, GameVersion.V1_8_9, (FishingHook) (Object) this);
	}
}
