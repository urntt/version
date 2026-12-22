package com.urntt.version.client.mixin.animation;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.component.SwingAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** What {@code LivingEntity.swing} starts a swing with, for {@code LegacySwings}. */
@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
	@Accessor("swingState")
	LivingEntity.SwingState version$getSwingState();

	@Invoker("getModifiedSwingDuration")
	int version$getModifiedSwingDuration(SwingAnimation animation);
}
