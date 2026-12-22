package com.urntt.version.mixin.combat;

import com.urntt.version.combat.LegacyMotion;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keeps the speed that the next motion packet sends for a 1.7.10 hit; see {@link LegacyMotion}. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMotionMixin implements LegacyMotion.Holder {
	@Unique
	private @Nullable Vec3 version$speedToSend;

	@Override
	public @Nullable Vec3 version$speedToSend() {
		return this.version$speedToSend;
	}

	@Override
	public void version$setSpeedToSend(final @Nullable Vec3 speed) {
		this.version$speedToSend = speed;
	}
}
