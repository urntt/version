package com.urntt.version.mixin.combat;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The extra knockback an entity's hits add: half of its attribute and its weapon's Knockback enchantment. */
@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
	@Invoker("getKnockback")
	float version$getKnockback(Entity target, DamageSource source);
}
