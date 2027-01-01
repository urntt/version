package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#ORB_MERGE}: vanilla lets experience orbs of the same value become one, new ones and those that lie together.
 * In 1.8.9, each stayed an entity of its own. Orbs that have merged before the feature was chosen stay one.
 */
@Mixin(ExperienceOrb.class)
public abstract class OrbMergingMixin {
	@ModifyReturnValue(method = "canMerge(Lnet/minecraft/world/entity/ExperienceOrb;II)Z", at = @At("RETURN"))
	private static boolean version$stayAlone(final boolean canMerge) {
		return canMerge && VersionRules.server(Features.ORB_MERGE) != GameVersion.V1_8_9;
	}
}
