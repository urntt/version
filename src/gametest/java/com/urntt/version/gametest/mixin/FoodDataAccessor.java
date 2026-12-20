package com.urntt.version.gametest.mixin;

import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: the exhaustion a player has collected, which vanilla does not expose. */
@Mixin(FoodData.class)
public interface FoodDataAccessor {
	@Accessor("exhaustionLevel")
	float versionTest$getExhaustion();

	@Accessor("exhaustionLevel")
	void versionTest$setExhaustion(float exhaustion);
}
