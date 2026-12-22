package com.urntt.version.gametest;

import com.urntt.version.client.compat.OneConfigBridge;
import java.util.Objects;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;

/**
 * Reaches OneConfig's screens and the mod's config tree for the client game tests, as OneConfig's page would. It
 * references OneConfig classes, so call it only while {@link OneConfigBridge#isAvailable()} reports OneConfig installed,
 * and on the client thread.
 */
final class OneConfigScreens {
	private OneConfigScreens() {
	}

	/** Opens OneConfig's mod list, which shows the mod's card. */
	static void openModList() {
		OneConfigUI.open();
	}

	static boolean isOneConfigScreen(final @Nullable Screen screen) {
		return screen != null && OneConfigUI.isOneConfigScreen(screen);
	}

	/** Sets a property as OneConfig's page does, and saves the file as OneConfig does when its screen closes. */
	static void set(final String id, final Object value) {
		Config config = config();
		property(config, id).set(value);
		config.save();
	}

	/** Presses a button on the mod's page. */
	static void press(final String id) {
		Object action = property(config(), id).getMetadata("runnable");
		((Runnable) Objects.requireNonNull(action, "button " + id + " has no action")).run();
	}

	/** What OneConfig's page reads about a property under {@code name}, for example the options of a drop-down. */
	static @Nullable Object metadata(final String id, final String name) {
		return property(config(), id).getMetadata(name);
	}

	@SuppressWarnings("unchecked")
	private static Property<Object> property(final Config config, final String id) {
		return (Property<Object>) Objects.requireNonNull(config.getTree().getProp(id), "no OneConfig property " + id);
	}

	private static Config config() {
		return (Config) OneConfigBridge.settings().orElseThrow();
	}
}
