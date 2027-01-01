package com.urntt.version.server;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.text.Texts;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.level.ServerPlayer;

/**
 * {@link Features#CHAT_LENGTH} on the server: holds back messages that were too long for 1.8.9. Its server disconnected those
 * who sent them; here, clients without the mod cannot know that they are too long.
 */
public final class ChatLength {
	/** The most characters of a message or command in 1.8.9. */
	public static final int LONGEST_1_8_9 = 100;

	private ChatLength() {
	}

	public static void register() {
		ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, chatType) -> allows(message, sender));
	}

	private static boolean allows(final PlayerChatMessage message, final ServerPlayer sender) {
		if (message.signedContent().length() <= LONGEST_1_8_9 || VersionRules.server(Features.CHAT_LENGTH) != GameVersion.V1_8_9) {
			return true;
		}
		sender.sendSystemMessage(Texts.translatable("message.version.chat_too_long", LONGEST_1_8_9));
		return false;
	}
}
