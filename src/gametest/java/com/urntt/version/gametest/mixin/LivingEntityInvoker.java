package com.urntt.version.gametest.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Test only: makes an entity that only the client has use an item, and lets its effects tick. */
@Mixin(LivingEntity.class)
public interface LivingEntityInvoker {
	@Invoker("setLivingEntityFlag")
	void versionTest$setFlag(int flag, boolean value);

	@Invoker("tickEffects")
	void versionTest$tickEffects();
}
