package com.urntt.version.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.client.camera.LegacyEyeHeight;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfig;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.fog.FogLight;
import com.urntt.version.client.light.ClientRelighting;
import com.urntt.version.client.texture.LegacyTextures;
import com.urntt.version.feature.Choices;
import com.urntt.version.network.SuggestionsPayload;
import com.urntt.version.server.ServerRules;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

public final class VersionClient implements ClientModInitializer {
	public static final String TOGGLE_KEY_NAME = "key.version.toggle";
	public static final String OPEN_SETTINGS_KEY_NAME = "key.version.open_settings";

	/** The main toggle's name, shared by the toggle message and the configuration screen. */
	public static final Component TOGGLE_NAME = Component.translatable(SettingKeys.ENABLED);
	/**
	 * Added to the toggle message on a server the multiplayer mode rules out, where only the display features change.
	 */
	public static final String LIMITED_MESSAGE = "message.version.limited";
	/** Action bar message shown when the toggle key is pressed while disabled mode is selected. */
	public static final Component UNAVAILABLE_MESSAGE = Component.translatable("message.version.unavailable");

	private static VersionConfig config;
	private static VersionController controller;
	private static LegacyTextures textures;
	/** The connection the controller's scene belongs to, or {@code null} outside a world. */
	private static @Nullable ClientPacketListener connection;
	/** The host's versions, which an integrated server reads on its own thread. */
	private static volatile Choices hostChoices = Choices.CURRENT;

	@Override
	public void onInitializeClient() {
		config = VersionConfig.load(VersionConfig.defaultPath());
		controller = new VersionController(config::effective, config::editable, ViaFabricPlusBridge.TARGET);
		VersionRules.setClient(controller::version);
		ServerRules.setHost(() -> hostChoices);
		config.setChangeListener(VersionClient::settingsChanged);
		OneConfigBridge.setChangeListener(VersionClient::settingsChanged);
		hostChoices = controller.hostChoices();
		textures = LegacyTextures.create(Minecraft.getInstance());

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "general"));
		KeyMapping toggleKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(TOGGLE_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));
		KeyMapping openSettingsKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(OPEN_SETTINGS_KEY_NAME, InputConstants.UNKNOWN.getValue(), category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (toggleKey.consumeClick()) {
				toggle(client);
			}
			while (openSettingsKey.consumeClick()) {
				VersionConfigScreen.open(client);
			}
			LegacyEyeHeight.tick(client);
			FogLight.tick(client);
			ClientRelighting.tick(client);
			textures.tick();
		});

		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> {
			connection = listener;
			controller.onJoin(Scene.of(client));
		});
		// The disconnect event may arrive on the network thread; the controller is only used on the client thread. A
		// late event of an earlier connection must not reset the one that has started since.
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
			if (connection == listener) {
				connection = null;
				controller.onDisconnect();
			}
		}));
		ClientPlayNetworking.registerGlobalReceiver(SuggestionsPayload.TYPE,
				(payload, context) -> controller.setSuggestions(Choices.fromIds(payload.versions())));
	}

	public static VersionConfig config() {
		return config;
	}

	public static VersionController controller() {
		return controller;
	}

	/** The textures of 1.8.9. */
	public static LegacyTextures textures() {
		return textures;
	}

	/**
	 * Refreshes the host's versions after a settings change, and lets an integrated server send them to the players of
	 * a LAN world.
	 */
	private static void settingsChanged() {
		hostChoices = controller.hostChoices();
		ServerRules.hostChanged();
	}

	/**
	 * Flips the main toggle in the settings of the configuration mode and shows the outcome on the action bar.
	 */
	private static void toggle(final Minecraft client) {
		Component message = switch (controller.toggle()) {
			case ENABLED -> controller.isLimited()
					? Component.translatable(LIMITED_MESSAGE, CommonComponents.optionStatus(TOGGLE_NAME, true))
					: CommonComponents.optionStatus(TOGGLE_NAME, true);
			case DISABLED -> CommonComponents.optionStatus(TOGGLE_NAME, false);
			case UNAVAILABLE -> UNAVAILABLE_MESSAGE;
		};
		if (client.player != null) {
			client.player.sendOverlayMessage(message);
		}
	}
}
