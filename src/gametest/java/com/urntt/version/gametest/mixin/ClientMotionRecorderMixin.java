package com.urntt.version.gametest.mixin;

import com.urntt.version.gametest.PlayerKnockbackScenarios;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the speeds the server sends the local player, which are what a player feels of a hit. */
@Mixin(ClientPacketListener.class)
public abstract class ClientMotionRecorderMixin {
	@Inject(method = "handleSetEntityMotion",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpMotion(Lnet/minecraft/world/phys/Vec3;)V"))
	private void versionTest$record(final ClientboundSetEntityMotionPacket packet, final CallbackInfo info) {
		if (Minecraft.getInstance().player != null && packet.id() == Minecraft.getInstance().player.getId()) {
			PlayerKnockbackScenarios.record(packet.movement());
		}
	}
}
