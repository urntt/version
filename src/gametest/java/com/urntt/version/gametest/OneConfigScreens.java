package com.urntt.version.gametest;

import com.urntt.version.client.compat.OneConfigBridge;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Node;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;

/**
 * Reaches OneConfig's screens and the mod's config tree for the client game tests, as OneConfig's page would. It
 * references OneConfig classes, so call it only while {@link OneConfigBridge#isAvailable()} reports OneConfig installed,
 * and on the client thread.
 */
final class OneConfigScreens {
	/** A control width that lets a setting share its row whatever its name. */
	private static final int NARROW = 1;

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

	/**
	 * The setting that shares a row with {@code id} on OneConfig's page: the next one in its group, if both ask for
	 * little enough width to share a row. {@code null} for a setting outside a group, which has a row of its own.
	 */
	static @Nullable String sharesRowWith(final String id) {
		for (Node node : config().getTree().map.values()) {
			if (node instanceof Tree group && group.get(id) != null) {
				List<Node> settings = List.copyOf(group.map.values());
				int index = settings.indexOf(group.get(id));
				Node next = index + 1 < settings.size() ? settings.get(index + 1) : null;
				return next != null && index % 2 == 0 && isNarrow(settings.get(index)) && isNarrow(next) ? next.getID() : null;
			}
		}
		return null;
	}

	private static boolean isNarrow(final Node setting) {
		return setting.getMetadata("controlWidth") instanceof Number width && width.intValue() <= NARROW;
	}

	private static Property<Object> property(final Config config, final String id) {
		return Objects.requireNonNull(find(config.getTree(), id), "no OneConfig property " + id);
	}

	/** Finds a property on the page or in one of its groups. */
	@SuppressWarnings("unchecked")
	private static @Nullable Property<Object> find(final Tree tree, final String id) {
		for (Node node : tree.map.values()) {
			if (node instanceof Tree group) {
				Property<Object> inGroup = find(group, id);
				if (inGroup != null) {
					return inGroup;
				}
			} else if (id.equals(node.getID())) {
				return (Property<Object>) node;
			}
		}
		return null;
	}

	private static Config config() {
		return (Config) OneConfigBridge.settings().orElseThrow();
	}
}
