package com.urntt.version.mixin.older;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.VersionMod;
import com.urntt.version.older.JoiningConnection;
import net.minecraft.network.protocol.common.ServerboundPongPacket;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Lets players of 1.16.5 and older join through ViaFabric. Fabric API starts with a ping, and only expects its answer once
 * the ping has been sent. ViaBackwards answers in place of these players while it is still being sent, so Fabric API
 * misses the answer and waits until they time out. No answer can come from a network that early, so all others are left
 * alone.
 */
@Mixin(ServerConfigurationPacketListenerImpl.class)
public abstract class JoiningConnectionMixin implements JoiningConnection {
	@Unique
	private static final Logger VERSION$LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);

	/** The thread that is sending the first packets, or {@code null}. */
	@Unique
	private volatile @Nullable Thread version$sender;
	@Unique
	private @Nullable ServerboundPongPacket version$earlyAnswer;

	@Override
	public boolean version$keep(final ServerboundPongPacket answer) {
		if (this.version$sender != Thread.currentThread() || this.version$earlyAnswer != null) {
			return false;
		}
		this.version$earlyAnswer = answer;
		return true;
	}

	@WrapMethod(method = "startConfiguration")
	private void version$answerAfterwards(final Operation<Void> original) {
		this.version$sender = Thread.currentThread();
		try {
			original.call();
		} finally {
			this.version$sender = null;
		}
		ServerboundPongPacket answer = this.version$earlyAnswer;
		if (answer != null) {
			this.version$earlyAnswer = null;
			VERSION$LOGGER.info("A ping to a joining player was answered before it was sent, passing the answer on now");
			((ServerConfigurationPacketListenerImpl) (Object) this).handlePong(answer);
		}
	}
}
