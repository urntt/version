package com.urntt.version.mixin.mob;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.lighting.LightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SPAWN_DARK}: vanilla has a limit of its own for the light of blocks, which is 0 in most dimensions. 1.8.9
 * ({@code HostileEntity.canSpawnAtLightLevel}) only had the one for all light, which vanilla still has, too.
 */
@Mixin(Monster.class)
public abstract class MonsterLightMixin {
	@ModifyExpressionValue(method = "isDarkEnoughToSpawn",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;monsterSpawnBlockLightLimit()I"))
	private static int version$blockLightLimit(final int limit) {
		return VersionRules.server(Features.SPAWN_DARK) == GameVersion.V1_8_9 ? LightEngine.MAX_LEVEL : limit;
	}
}
