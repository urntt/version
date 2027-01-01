package com.urntt.version.client.compat.oneconfig;

import com.urntt.version.VersionMod;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.config.EditableSettings;
import com.urntt.version.client.config.SceneRules;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionValues;
import com.urntt.version.client.texture.LegacyTexturesScreen;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.locale.Language;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.MetaKeys;
import org.polyfrost.oneconfig.api.config.v1.Node;
import org.polyfrost.oneconfig.api.config.v1.Properties;
import org.polyfrost.oneconfig.api.config.v1.Property;
import org.polyfrost.oneconfig.api.config.v1.Tree;
import org.polyfrost.oneconfig.api.config.v1.Visualizer;

/**
 * The settings registered with OneConfig, built from the feature registry instead of annotated fields: the main
 * toggle, a button per preset, and under each category a drop-down of its features' versions. The features a server
 * suggests versions for come first, in an expandable group, because only there OneConfig puts two settings on a row:
 * the drop-down and its "follow server" checkbox. A version is stored by its id, so saved settings keep their meaning
 * when a feature gains a version. The one setting that is not a feature, the swing on clicks, follows the feature it
 * belongs to. There are no scene rules.
 *
 * <p>Values are always written through their property in the config tree, then saved: OneConfig's card, menus, and
 * file only follow the property.
 */
public final class VersionOneConfig extends Config implements EditableSettings {
	/** Metadata of a drop-down: the values stored for its options, in their order. */
	private static final String OPTION_VALUES = "optionValues";
	/**
	 * Metadata of a setting in a group: the width its control needs. OneConfig puts two settings on a row only while
	 * their names and this fit half of it. Asking for almost nothing keeps every feature and its checkbox together, and
	 * OneConfig wraps the names that are too long.
	 */
	private static final String CONTROL_WIDTH = "controlWidth";
	private static final int SHARED_ROW = 1;
	/** Metadata of a button: its text, and what it runs. */
	private static final String BUTTON_TEXT = "text";
	private static final String BUTTON_ACTION = "runnable";

	/** The chosen versions, or {@code null} after a change: every frame asks for them many times. */
	private volatile @Nullable Choices choices;

	public VersionOneConfig() {
		super(OneConfigBridge.CONFIG_FILE_NAME, "/assets/version/icon.png", VersionMod.MOD_ID, Config.Category.UTILITY);
	}

	@Override
	protected Tree makeTree() {
		Tree tree = Tree.tree(this.id);
		// Left without the master toggle's metadata, so the page keeps its settings editable while it is off.
		tree.put(toggle(OneConfigBridge.ENABLED_PROPERTY, SettingKeys.ENABLED, VersionValues.ONECONFIG_DEFAULTS.enabled(),
				Visualizer.SwitchVisualizer.class));
		for (GameVersion version : GameVersion.NEWEST_FIRST) {
			tree.put(this.presetButton(version));
		}
		tree.put(button(OneConfigBridge.LEGACY_TEXTURES_PROPERTY, SettingKeys.SECTION_LEGACY_TEXTURES,
				SettingKeys.LEGACY_TEXTURES + SettingKeys.DESCRIPTION, Language.getInstance().getOrDefault(SettingKeys.ONECONFIG_OPEN),
				// Without a screen to go back to, because OneConfig's would not know that it is open again.
				() -> Minecraft.getInstance().gui.setScreen(new LegacyTexturesScreen(null, VersionClient.textures().files()))));
		// OneConfig's Config has a Category of its own, which hides the mod's.
		for (com.urntt.version.feature.Category category : com.urntt.version.feature.Category.values()) {
			Tree suggested = new Tree(OneConfigBridge.suggestedGroup(category), SettingKeys.ONECONFIG_SUGGESTED,
					SettingKeys.ONECONFIG_SUGGESTED + SettingKeys.DESCRIPTION, null);
			List<Property<?>> others = new ArrayList<>();
			for (Feature feature : Features.ALL) {
				if (feature.category() != category) {
					continue;
				}
				if (feature.kind().isSuggested()) {
					suggested.put(sharingRow(versionDropdown(feature)));
					suggested.put(sharingRow(toggle(OneConfigBridge.followServerProperty(feature), SettingKeys.FOLLOW_SERVER,
							VersionValues.ONECONFIG_DEFAULTS.followsServer(feature), Visualizer.CheckboxVisualizer.class)));
				} else {
					others.add(versionDropdown(feature));
					if (feature == Features.SWING_WHILE_USING) {
						others.add(toggle(OneConfigBridge.SWING_ON_CLICKS_PROPERTY, SettingKeys.SWING_ON_CLICKS,
								VersionValues.ONECONFIG_DEFAULTS.swingOnClicks(), Visualizer.CheckboxVisualizer.class));
					}
				}
			}
			if (!suggested.map.isEmpty()) {
				tree.put(onTab(suggested, category.nameKey()));
			}
			others.forEach(property -> tree.put(onTab(property, category.nameKey())));
		}
		return tree;
	}

	@Override
	protected void onInitialized(final Tree tree) {
		this.choices = null;
		this.followChanges(tree);
	}

	/** Changes from OneConfig's page, its card, or a profile reach the mod as its own settings' changes do. */
	private void followChanges(final Tree tree) {
		tree.onAll((id, node) -> {
			if (node instanceof Tree group) {
				this.followChanges(group);
			} else if (node instanceof Property<?> property) {
				property.addCallback(value -> {
					this.choices = null;
					OneConfigBridge.changed();
					return false;
				});
			}
		});
	}

	@Override
	public boolean enabled() {
		return Boolean.TRUE.equals(this.value(OneConfigBridge.ENABLED_PROPERTY));
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.getTree().getProp(OneConfigBridge.ENABLED_PROPERTY).setAs(enabled);
		this.save();
	}

	@Override
	public @Nullable SceneRules sceneRules() {
		return null;
	}

	@Override
	public Choices choices() {
		Choices choices = this.choices;
		if (choices == null) {
			choices = this.readChoices();
			this.choices = choices;
		}
		return choices;
	}

	private Choices readChoices() {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			if (this.value(versionPath(feature)) instanceof String id) {
				GameVersion.byId(id).ifPresent(version -> versions.put(feature, version));
			}
		}
		return Choices.of(versions);
	}

	@Override
	public boolean followsServer(final Feature feature) {
		return !Boolean.FALSE.equals(this.value(OneConfigBridge.suggestedGroup(feature.category()),
				OneConfigBridge.followServerProperty(feature)));
	}

	@Override
	public boolean swingOnClicks() {
		return Boolean.TRUE.equals(this.value(OneConfigBridge.SWING_ON_CLICKS_PROPERTY));
	}

	/** Sets every feature to its version for {@code version}, as {@link Choices#preset} chooses it, and saves once. */
	private void applyPreset(final GameVersion version) {
		Choices preset = Choices.preset(version);
		for (Feature feature : Features.ALL) {
			this.getTree().getProp(versionPath(feature)).setAs(preset.get(feature).id());
		}
		this.save();
	}

	/** The value of the property at {@code path}, or {@code null} before OneConfig has set up the tree. */
	private @Nullable Object value(final String... path) {
		Tree tree = this.getTree();
		Property<?> property = tree == null ? null : tree.getProp(path);
		return property == null ? null : property.get();
	}

	/** Where the tree keeps a feature's version. */
	private static String[] versionPath(final Feature feature) {
		String id = OneConfigBridge.versionProperty(feature);
		return feature.kind().isSuggested() ? new String[] {OneConfigBridge.suggestedGroup(feature.category()), id}
				: new String[] {id};
	}

	private static Property<Boolean> toggle(final String id, final String key, final boolean value,
			final Class<? extends Visualizer> visualizer) {
		Property<Boolean> property = Properties.simple(id, key, key + SettingKeys.DESCRIPTION, value, Boolean.TYPE);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), visualizer);
		return property;
	}

	/** Shows a setting or a group on the page's tab with the title {@code titleKey}. */
	private static Node onTab(final Node node, final String titleKey) {
		node.addMetadata(MetaKeys.CATEGORY.getName(), titleKey);
		return node;
	}

	private static Property<?> sharingRow(final Property<?> property) {
		property.addMetadata(CONTROL_WIDTH, SHARED_ROW);
		return property;
	}

	private Property<Void> presetButton(final GameVersion version) {
		return button(OneConfigBridge.presetProperty(version), SettingKeys.ONECONFIG_PRESET,
				SettingKeys.ONECONFIG_PRESET + SettingKeys.DESCRIPTION, version.displayName(), () -> this.applyPreset(version));
	}

	private static Property<Void> button(final String id, final String nameKey, final String descriptionKey, final String text, final Runnable action) {
		Property<Void> property = Properties.dummy(id, nameKey, descriptionKey);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.ButtonVisualizer.class);
		property.addMetadata(BUTTON_TEXT, text);
		property.addMetadata(BUTTON_ACTION, action);
		return property;
	}

	/** A drop-down of the feature's versions, labelled with their names and stored by their ids. */
	private static Property<String> versionDropdown(final Feature feature) {
		Property<String> property = Properties.simple(OneConfigBridge.versionProperty(feature), feature.nameKey(),
				feature.descriptionKey(), GameVersion.CURRENT.id(), String.class);
		property.addMetadata(MetaKeys.VISUALIZER.getName(), Visualizer.DropdownVisualizer.class);
		property.addMetadata(MetaKeys.OPTIONS.getName(), feature.versions().stream().map(GameVersion::displayName).toList());
		property.addMetadata(OPTION_VALUES, feature.versions().stream().map(GameVersion::id).toList());
		return property;
	}
}
