package com.urntt.version.client.mixin.movement;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * {@link Features#SOUL_SAND}, for the local player only. After a move, vanilla multiplies the horizontal speed by the
 * speed factor of one block: the one at the feet, or else the one below that affects the movement
 * ({@code Entity.getBlockSpeedFactor}), 0.4 for soul sand. 1.8.9 multiplied it by 0.4 for every soul sand block in the
 * box shrunk by 0.001 ({@code Entity.checkBlockCollision}, {@code SoulSandBlock.onEntityCollision}). Here soul sand is
 * taken out of vanilla's factor, and each soul sand block the box touches multiplies it by 0.4.
 */
@Mixin(Entity.class)
public abstract class EntitySpeedFactorMixin {
	/** What each soul sand block multiplied the horizontal speed by in 1.8.9. */
	private static final float SOUL_SAND_FACTOR_1_8_9 = 0.4F;
	/** How much 1.8.9 shrank the box on every side to look for the blocks it touches. */
	private static final double INSET = 0.001;

	@WrapOperation(method = "getBlockSpeedFactor",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/Block;getSpeedFactor()F"))
	private float version$withoutSoulSand(final Block block, final Operation<Float> original) {
		if (block == Blocks.SOUL_SAND && this.version$followsLegacySoulSand()) {
			return 1.0F;
		}
		return original.call(block);
	}

	@WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBlockSpeedFactor()F"))
	private float version$soulSandPerBlock(final Entity entity, final Operation<Float> original) {
		float factor = original.call(entity);
		if (!this.version$followsLegacySoulSand()) {
			return factor;
		}
		AABB box = entity.getBoundingBox().deflate(INSET);
		for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ),
				BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
			if (entity.level().getBlockState(pos).is(Blocks.SOUL_SAND)) {
				factor *= SOUL_SAND_FACTOR_1_8_9;
			}
		}
		return factor;
	}

	private boolean version$followsLegacySoulSand() {
		return (Object) this instanceof LocalPlayer && VersionRules.clientIs(Features.SOUL_SAND, GameVersion.V1_8_9);
	}
}
