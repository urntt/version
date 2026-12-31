package com.urntt.version.mixin.mob;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.zombie.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#BABY_ZOMBIE_SUN}: in 1.8.9 ({@code ZombieEntity.tickMovement}), the sun only set fire to grown zombies. */
@Mixin(Mob.class)
public abstract class SunlitZombieMixin {
	@ModifyExpressionValue(method = "aiStep", at = @At(value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/entity/Mob;is(Lnet/minecraft/tags/TagKey;)Z"))
	private boolean version$burn(final boolean burns) {
		return burns && !((Object) this instanceof Zombie zombie && zombie.isBaby()
				&& VersionRules.is(Features.BABY_ZOMBIE_SUN, GameVersion.V1_8_9, zombie));
	}
}
