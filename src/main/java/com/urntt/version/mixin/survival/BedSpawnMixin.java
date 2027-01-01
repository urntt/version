package com.urntt.version.mixin.survival;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.storage.LevelData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * {@link Features#BED_SPAWN}: vanilla's beds become the place to respawn with a click, and the chat tells of it. In 1.8.9
 * ({@code PlayerEntity.wakeUp}), they did when a player got up again, unless something had woken them.
 */
@Mixin(ServerPlayer.class)
public abstract class BedSpawnMixin {
	@WrapOperation(method = "startSleepInBed", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;"
			+ "setRespawnPosition(Lnet/minecraft/server/level/ServerPlayer$RespawnConfig;Z)V"))
	private void version$onlySleep(final ServerPlayer player, final ServerPlayer.RespawnConfig place, final boolean tell,
			final Operation<Void> original) {
		if (VersionRules.server(Features.BED_SPAWN) != GameVersion.V1_8_9) {
			original.call(player, place, tell);
		}
	}

	@Inject(method = "stopSleepInBed", at = @At("HEAD"))
	private void version$wakeUp(final boolean isWoken, final boolean updateLevelList, final CallbackInfo ci) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		if (isWoken || VersionRules.server(Features.BED_SPAWN) != GameVersion.V1_8_9) {
			return;
		}
		BlockPos bed = self.getSleepingPos().orElse(null);
		if (bed != null && self.level().getBlockState(bed).getBlock() instanceof AbstractBedBlock block
				&& block.getBedRule(self.level(), bed).canSetSpawn(self.level())) {
			self.setRespawnPosition(new ServerPlayer.RespawnConfig(
					LevelData.RespawnData.of(self.level().dimension(), bed, self.getYRot(), self.getXRot()), false), false);
		}
	}
}
