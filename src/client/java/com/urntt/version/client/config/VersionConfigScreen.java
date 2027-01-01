package com.urntt.version.client.config;

import com.urntt.version.client.VersionClient;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.client.texture.LegacyFiles;
import com.urntt.version.client.texture.LegacyTexturesScreen;
import com.urntt.version.feature.Category;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The configuration screen, built from vanilla widgets in the style of the author's other mods. From top to bottom:
 * the mode button, the presets, the main toggle, one section per category with a version button per feature (next to
 * its "follow server" checkbox where servers suggest a version, and Swing While Using Items next to the checkbox that
 * adds swings on clicks), the textures of 1.8.9 that the mod has found, and the defaults, reset, and multiplayer
 * sections. The settings can only be edited in custom mode; otherwise they are greyed out and show the values that
 * apply. OneConfig mode adds a button that opens OneConfig's page and has no defaults, reset, or multiplayer sections.
 */
public final class VersionConfigScreen extends OptionsSubScreen {
	private static final Component MULTIPLAYER_WARNING = Component.translatable(SettingKeys.MULTIPLAYER_WARNING);
	/** The opacity of a checkbox that cannot be changed. */
	private static final float GREYED_OUT = 0.5F;

	private final VersionConfig config = VersionClient.config();

	public VersionConfigScreen(final @Nullable Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(SettingKeys.TITLE));
	}

	@Override
	protected void addOptions() {
		if (this.list == null) {
			return;
		}
		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		VersionSettings shown = this.config.effective();

		this.list.addBig(this.createModeButton(mode));
		if (mode == ConfigMode.ONECONFIG) {
			this.list.addBig(Button.builder(Component.translatable(SettingKeys.OPEN_ONECONFIG),
					button -> OneConfigBridge.openOneConfig()).build());
		}
		this.addGroup(SettingKeys.SECTION_PRESETS, GameVersion.NEWEST_FIRST.stream()
				.<AbstractWidget>map(version -> this.presetButton(version, editable)).toList());
		this.addGroup(SettingKeys.SECTION_CURRENT, List.of(
				toggle(SettingKeys.ENABLED, shown.enabled(), editable, this.config::setEnabled)));

		Optional<Choices> suggestions = VersionClient.controller().suggestions();
		for (Category category : Category.values()) {
			List<Feature> features = Features.ALL.stream().filter(feature -> feature.category() == category).toList();
			if (features.isEmpty()) {
				continue;
			}
			this.list.addHeader(Component.translatable(category.nameKey()));
			for (Feature feature : features) {
				List<AbstractWidget> row = new ArrayList<>();
				if (feature == Features.SWING_WHILE_USING) {
					Checkbox swingOnClicks = this.swingOnClicksCheckbox(shown);
					row.add(this.versionButton(feature, shown, suggestions, editable,
							version -> setEditable(swingOnClicks, editable && version == GameVersion.V1_7_10)));
					row.add(swingOnClicks);
				} else {
					row.add(this.versionButton(feature, shown, suggestions, editable, version -> {
					}));
				}
				if (feature.kind().isSuggested()) {
					row.add(this.followServerCheckbox(feature, shown, editable));
				}
				this.list.addSmall(row);
			}
		}

		LegacyFiles files = VersionClient.textures().files();
		this.addGroup(SettingKeys.SECTION_LEGACY_TEXTURES, List.of(
				Button.builder(Component.translatable(SettingKeys.LEGACY_TEXTURES, files.present(), files.total()),
								button -> this.minecraft.gui.setScreen(new LegacyTexturesScreen(this, files)))
						.tooltip(Tooltip.create(Component.translatable(SettingKeys.LEGACY_TEXTURES + SettingKeys.DESCRIPTION)))
						.build()));

		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(rules, editable);
		}
	}

	/** A feature's version button. {@code versionListener} learns the version it shows, now and after every change. */
	private CycleButton<GameVersion> versionButton(final Feature feature, final VersionSettings shown,
			final Optional<Choices> suggestions, final boolean editable, final Consumer<GameVersion> versionListener) {
		Component description = Component.translatable(feature.descriptionKey());
		// The kind follows the behavior without a blank line, set apart in grey, so that tooltips stay short.
		Component kind = Component.translatable(feature.kind().descriptionKey()).withStyle(ChatFormatting.GRAY);
		CycleButton<GameVersion> button = CycleButton.builder(GameVersion::label, shown.choices().get(feature))
				.withValues(feature.versions())
				.withTooltip(value -> {
					List<Component> lines = new ArrayList<>(List.of(description, CommonComponents.EMPTY,
							Component.translatable(feature.behaviorKey(value)), kind));
					if (feature.kind().isSuggested() && suggestions.isPresent()) {
						lines.add(Component.translatable(SettingKeys.SUGGESTED, suggestions.get().get(feature).label()));
					}
					return Tooltip.create(CommonComponents.joinLines(lines));
				})
				.create(Component.translatable(feature.nameKey()), (cycle, value) -> {
					this.config.setVersion(feature, value);
					versionListener.accept(value);
				});
		button.active = editable;
		versionListener.accept(shown.choices().get(feature));
		return button;
	}

	private Checkbox followServerCheckbox(final Feature feature, final VersionSettings shown, final boolean editable) {
		Checkbox checkbox = Checkbox.builder(Component.translatable(SettingKeys.FOLLOW_SERVER), this.font)
				.selected(shown.followsServer(feature))
				.onValueChange((box, value) -> this.config.setFollowServer(feature, value))
				.build();
		// The builder only keeps a tooltip for a label that is cut off.
		checkbox.setTooltip(Tooltip.create(Component.translatable(SettingKeys.FOLLOW_SERVER + SettingKeys.DESCRIPTION)));
		setEditable(checkbox, editable);
		return checkbox;
	}

	/** Whether clicks swing the arm during a use, next to the feature that shows the swing. */
	private Checkbox swingOnClicksCheckbox(final VersionSettings shown) {
		Checkbox checkbox = Checkbox.builder(Component.translatable(SettingKeys.SWING_ON_CLICKS), this.font)
				.selected(shown.swingOnClicks())
				.onValueChange((box, value) -> this.config.setSwingOnClicks(value))
				.build();
		checkbox.setTooltip(Tooltip.create(Component.translatable(SettingKeys.SWING_ON_CLICKS + SettingKeys.DESCRIPTION)));
		return checkbox;
	}

	private static void setEditable(final Checkbox checkbox, final boolean editable) {
		checkbox.active = editable;
		// Vanilla draws a checkbox that cannot be clicked like any other.
		checkbox.setAlpha(editable ? 1.0F : GREYED_OUT);
	}

	private Button presetButton(final GameVersion version, final boolean editable) {
		Button button = Button.builder(Component.translatable(SettingKeys.PRESET, version.label()), clicked -> {
					this.config.applyPreset(version);
					// Every version button changes, so start over.
					this.minecraft.gui.setScreen(new VersionConfigScreen(this.lastScreen));
				})
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.PRESET + SettingKeys.DESCRIPTION, version.label())))
				.build();
		button.active = editable;
		return button;
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules. */
	private void addSceneRules(final SceneRules rules, final boolean editable) {
		this.addGroup(SettingKeys.SECTION_DEFAULTS, List.of(
				toggle(SettingKeys.SINGLEPLAYER_DEFAULT, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				toggle(SettingKeys.MULTIPLAYER_DEFAULT, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));
		this.addGroup(SettingKeys.SECTION_RESET, List.of(
				toggle(SettingKeys.RESET_ON_WORLD_EXIT, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				toggle(SettingKeys.RESET_ON_GAME_EXIT, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		CycleButton<MultiplayerMode> multiplayerMode = CycleButton.builder(MultiplayerMode::label, rules.multiplayerMode())
				.withValues(List.of(MultiplayerMode.values()))
				.withTooltip(value -> Tooltip.create(
						CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)))
				.create(Component.translatable(SettingKeys.MULTIPLAYER_MODE),
						(button, value) -> this.config.setMultiplayerMode(value));
		multiplayerMode.active = editable;
		Button servers = Button.builder(Component.translatable(SettingKeys.EDIT_SERVERS),
						button -> this.minecraft.gui.setScreen(new ServerListScreen(this, this.config)))
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION)))
				.build();
		servers.active = editable;
		this.addGroup(SettingKeys.SECTION_MULTIPLAYER, List.of(multiplayerMode, servers));
	}

	private CycleButton<ConfigMode> createModeButton(final ConfigMode mode) {
		List<ConfigMode> modes = OneConfigBridge.isAvailable()
				? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		boolean oneConfigMissing = this.config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable();
		return CycleButton.builder(ConfigMode::label, mode)
				.withValues(modes)
				.withTooltip(value -> Tooltip.create(oneConfigMissing && value == mode
						? Component.translatable(SettingKeys.ONECONFIG_MISSING)
						// OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does.
						: value == ConfigMode.ONECONFIG
								? CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)
								: value.description()))
				.create(Component.translatable(SettingKeys.MODE), (button, value) -> {
					this.config.setMode(value);
					// The settings below change their values and whether they can be edited, so start over.
					this.minecraft.gui.setScreen(new VersionConfigScreen(this.lastScreen));
				});
	}

	/** Adds a header and the widgets below it: one full-width widget, or two per row. */
	private void addGroup(final String headerKey, final List<AbstractWidget> widgets) {
		if (this.list == null) {
			return;
		}
		this.list.addHeader(Component.translatable(headerKey));
		if (widgets.size() == 1) {
			this.list.addBig(widgets.getFirst());
		} else {
			this.list.addSmall(widgets);
		}
	}

	private static CycleButton<Boolean> toggle(final String key, final boolean value, final boolean editable,
			final Consumer<Boolean> setter) {
		Tooltip tooltip = Tooltip.create(Component.translatable(key + SettingKeys.DESCRIPTION));
		CycleButton<Boolean> button = CycleButton.onOffBuilder(value)
				.withTooltip(ignored -> tooltip)
				.create(Component.translatable(key), (cycleButton, newValue) -> setter.accept(newValue));
		button.active = editable;
		return button;
	}

	/** Shows the screen on top of whatever screen is open. */
	public static void open(final Minecraft minecraft) {
		minecraft.gui.setScreen(new VersionConfigScreen(minecraft.gui.screen()));
	}
}
