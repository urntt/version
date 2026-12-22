package com.urntt.version.client.compat.oneconfig;

import com.urntt.version.VersionMod;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.MetaKeys;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.Visualizer;

/**
 * The settings registered with OneConfig, built from the feature registry instead of annotated fields: the main
 * toggle, a button per preset, and for each feature, under its category, a drop-down of its versions and, where a
 * server suggests a version, a "follow server" switch. A version is stored by its id, so saved settings keep their
 * meaning when a feature gains a version. There are no scene rules.
 *
 * <p>Values are always written through their property in the config tree, then saved: OneConfig's card, menus, and
 * file only follow the property.
 */
public final class VersionOneConfig extends Config implements EditableSettings {
	/** The presets the page offers, as the mod's own screen does. */
	private static final List<GameVersion> PRESETS = List.of(GameVersion.CURRENT, GameVersion.V1_8_9);
	/** Metadata of a drop-down: the values stored for its options, in their order. */
	private static final String OPTION_VALUES = "optionValues";
	/** Metadata of a button: its text, and what it runs. */
	private static final String BUTTON_TEXT = "text";
	private static final String BUTTON_ACTION = "runnable";

	public VersionOneConfig() {
		super(OneConfigBridge.CONFIG_FILE_NAME, "/assets/version/icon.png", VersionMod.MOD_ID, Category.UTILITY);
	}

	@Override
	protected Tree makeTree() {
		Tree tree = Tree.tree(this.id);
		// Left without the master toggle's metadata, so the page keeps its settings editable while it is off.
		tree.put(this.toggle(OneConfigBridge.ENABLED_PROPERTY, SettingKeys.ENABLED, VersionValues.ONECONFIG_DEFAULTS.enabled(),
				null));
		for (GameVersion version : PRESETS) {
			tree.put(this.presetButton(version));
		}
		for (Feature feature : Features.ALL) {
			String category = feature.category().nameKey();
			tree.put(versionDropdown(feature, category));
			if (feature.kind().isSuggested()) {
				tree.put(this.toggle(OneConfigBridge.followServerProperty(feature), SettingKeys.FOLLOW_SERVER,
						VersionValues.ONECONFIG_DEFAULTS.followsServer(feature), category));
			}
		}
		return tree;
	}

	@Override
	protected void onInitialized(final Tree tree) {
		// Changes from OneConfig's page, its card, or a profile reach the mod as its own settings' changes do.
		tree.onAllProps((id, property) -> property.addCallback(value -> {
			OneConfigBridge.changed();
			return false;
		}));
	}

	@Override
	public boolean enabled() {
		return Boolean.TRUE.equals(this.value(OneConfigBridge.ENABLED_PROPERTY));
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.property(OneConfigBridge.ENABLED_PROPERTY).setAs(enabled);
		this.save();
	}

	@Override
	public @Nullable SceneRules sceneRules() {
		return null;
	}

	@Override
	public Choices choices() {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			if (this.value(OneConfigBridge.versionProperty(feature)) instanceof String id) {
				GameVersion.byId(id).ifPresent(version -> versions.put(feature, version));
			}
		}
		return Choices.of(versions);
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return !Boolean.FALSE.equals(this.value(OneConfigBridge.followServerProperty(feature)));
	}

	/** Sets every feature to its version for {@code version}, as {@link Choices#preset} chooses it, and saves once. */
	private void applyPreset(final GameVersion version) {
		Choices preset = Choices.preset(version);
		for (Feature feature : Features.ALL) {
			this.property(OneConfigBridge.versionProperty(feature)).setAs(preset.get(feature).id());
		}
		this.save();
	}

	/** A property's value, or {@code null} before OneConfig has set up the tree or for an unknown property. */
	private @Nullable Object value(final String id) {
		Tree tree = this.getTree();
		Property<?> property = tree == null ? null : tree.getProp(id);
		return property == null ? null : property.get();
	}

	private Property<?> property(final String id) {
		return this.getTree().getProp(id);
	}

	private Property<Boolean> toggle(final String id, final String key, final boolean value, final @Nullable String category) {
		Property<Boolean> property = Properties.simple(id, key, key + SettingKeys.DESCRIPTION, value, Boolean.TYPE);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.SwitchVisualizer.class);
		if (category != null) {
			property.addMetadata(MetaKeys.CATEGORY.getName(), category);
		}
		return property;
	}

	private Property<Void> presetButton(final GameVersion version) {
		Property<Void> property = Properties.dummy(OneConfigBridge.presetProperty(version), SettingKeys.ONECONFIG_PRESET,
				SettingKeys.ONECONFIG_PRESET + SettingKeys.DESCRIPTION);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.ButtonVisualizer.class);
		property.addMetadata(BUTTON_TEXT, version.displayName());
		property.addMetadata(BUTTON_ACTION, (Runnable) () -> this.applyPreset(version));
		return property;
	}

	/** A drop-down of the feature's versions, labelled with their names and stored by their ids. */
	private static Property<String> versionDropdown(final Feature feature, final String category) {
		Property<String> property = Properties.simple(OneConfigBridge.versionProperty(feature), feature.nameKey(),
				feature.descriptionKey(), GameVersion.CURRENT.id(), String.class);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.DropdownVisualizer.class);
		property.addMetadata(MetaKeys.CATEGORY.getName(), category);
		property.addMetadata(MetaKeys.OPTIONS.getName(), feature.versions().stream().map(GameVersion::displayName).toList());
		property.addMetadata(OPTION_VALUES, feature.versions().stream().map(GameVersion::id).toList());
		return property;
	}
}
