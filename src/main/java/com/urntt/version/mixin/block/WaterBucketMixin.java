package com.urntt.version.mixin.block;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.urntt.version.block.LegacyWater;
import com.urntt.version.feature.Features;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlockContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;

/** {@link Features#WATERLOGGING}: 1.8.9's buckets pour next to the block that they are used on, and take the place of ladders and rails. */
@Mixin(BucketItem.class)
public abstract class WaterBucketMixin {
	/** The constants in between are the casts after the checks. */
	@WrapOperation(method = {"use", "emptyContents"}, constant = {@Constant(classValue = LiquidBlockContainer.class, ordinal = 0),
			@Constant(classValue = LiquidBlockContainer.class, ordinal = 2)})
	private boolean version$takesWater(final Object block, final Operation<Boolean> original, @Local(argsOnly = true) final Level level) {
		return original.call(block) && !LegacyWater.isDry(level, (Block) block);
	}
}
