package com.urntt.version.gametest;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;

/**
 * Keeps the command dispatcher of the latest server that started. Since 26.4, {@code Commands} no longer exposes its
 * dispatcher, so the tests listen to Fabric's registration event, which fires after vanilla and this mod registered
 * their commands.
 */
final class CapturedCommands {
	private static final AtomicReference<CommandDispatcher<CommandSourceStack>> LATEST = new AtomicReference<>();
	private static boolean listening;

	private CapturedCommands() {
	}

	/** Starts listening. Call this before the server whose commands a test checks starts. */
	static synchronized void listen() {
		if (!listening) {
			listening = true;
			CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> LATEST.set(dispatcher));
		}
	}

	static CommandDispatcher<CommandSourceStack> latest() {
		return Objects.requireNonNull(LATEST.get(), "no server has registered its commands since listen()");
	}
}
