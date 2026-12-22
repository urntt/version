package com.urntt.version.client.mixin.combat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.urntt.version.client.combat.LegacyMobMotion;
import com.urntt.version.feature.Features;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link Features#MOB_MOTION}: collisions stop a mob that the client moves itself; see {@link LegacyMobMotion}. */
@Mixin(Entity.class)
public abstract class EntitySimulationMixin {
	@ModifyReturnValue(method = "canSimulateMovement", at = @At("RETURN"))
	private boolean version$simulates(final boolean simulates) {
		return simulates || LegacyMobMotion.simulates((Entity) (Object) this);
	}
}
