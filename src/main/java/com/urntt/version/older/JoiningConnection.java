package com.urntt.version.older;

import net.minecraft.network.protocol.common.ServerboundPongPacket;

/** Added to the server's connection to every player who is about to enter the world. */
public interface JoiningConnection {
	/** Returns whether it keeps {@code answer} for later, because it has come before its question has been sent. */
	boolean version$keep(ServerboundPongPacket answer);
}
