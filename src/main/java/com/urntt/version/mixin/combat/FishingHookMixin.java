package com.urntt.version.mixin.combat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#ROD_HIT}: vanilla's bobber hooks any entity it hits. 1.8.9's ({@code FishingBobberEntity.tick}) first
 * hurt it by 0 as a thrown projectile, which still knocks a mob back and plays its hurt effect, and only hooked it if
 * that counted. Players ignore damage of 0, in both versions, so a 1.8.9 bobber neither pushes nor hooks them.
 */
@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
	@WrapOperation(method = "onHitEntity", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/projectile/FishingHook;setHookedEntity(Lnet/minecraft/world/entity/Entity;)V"))
	private void version$hurtBeforeHooking(final FishingHook hook, final Entity entity, final Operation<Void> original) {
		if (hook.level() instanceof ServerLevel level && VersionRules.is(Features.ROD_HIT, GameVersion.V1_8_9, hook)) {
			if (entity.hurtServer(level, hook.damageSources().thrown(hook, hook.getOwner()), 0.0F)) {
				original.call(hook, entity);
			}
			return;
		}
		original.call(hook, entity);
	}
}
