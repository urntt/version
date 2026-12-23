package com.urntt.version.client.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.urntt.version.VersionMod;
import com.urntt.version.client.compat.OneConfigBridge;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The mod's own settings and the configuration mode, persisted as JSON. Every change is written to disk immediately
 * and then reported to the change listener.
 */
public final class VersionConfig implements EditableSettings {
	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path path;
	private final Settings settings;
	/** The chosen versions, rebuilt on every change: every frame asks for them many times. */
	private Choices choices;
	/** The scene rules, rebuilt like {@link #choices}. */
	private SceneRules sceneRules;
	private Runnable changeListener = () -> {
	};

	private VersionConfig(final Path path, final Settings settings) {
		this.path = path;
		this.settings = settings;
		this.choices = readChoices(settings);
		this.sceneRules = readSceneRules(settings);
	}

	/**
	 * Returns the location of the config file in the Fabric config directory.
	 */
	public static Path defaultPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(VersionMod.MOD_ID + ".json");
	}

	/**
	 * Loads the configuration from {@code path}. A missing file is created with the defaults. A readable file is
	 * rewritten with any settings it lacks. An unreadable file falls back to the defaults and is left untouched
	 * until the next change is saved.
	 */
	public static VersionConfig load(final Path path) {
		if (Files.notExists(path)) {
			VersionConfig config = new VersionConfig(path, Settings.defaults());
			config.write();
			return config;
		}

		Settings settings;
		try {
			settings = GSON.fromJson(Files.readString(path), Settings.class);
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Failed to read config file {}, using defaults", path, e);
			return new VersionConfig(path, Settings.defaults());
		}

		if (settings == null) {
			settings = Settings.defaults();
		}
		settings.normalize();
		VersionConfig config = new VersionConfig(path, settings);
		config.write();
		return config;
	}

	/** Sets what runs after every saved change. */
	public void setChangeListener(final Runnable listener) {
		this.changeListener = listener;
	}

	/** The mode the player chose, or {@code null} until the player chooses one. */
	public @Nullable ConfigMode storedMode() {
		return this.settings.mode;
	}

	/**
	 * The mode that applies. Until the player chooses one, OneConfig mode while OneConfig is installed and custom mode
	 * otherwise. A chosen OneConfig mode behaves as custom mode while OneConfig is missing, and stays stored.
	 */
	public ConfigMode effectiveMode() {
		boolean oneConfig = OneConfigBridge.isAvailable();
		ConfigMode mode = this.settings.mode;
		if (mode == null) {
			return oneConfig ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		}
		return mode == ConfigMode.ONECONFIG && !oneConfig ? ConfigMode.CUSTOM : mode;
	}

	public void setMode(final ConfigMode mode) {
		this.settings.mode = mode;
		this.save();
	}

	/** The settings that apply in the {@linkplain #effectiveMode() effective mode}. */
	public VersionSettings effective() {
		return switch (this.effectiveMode()) {
			case DISABLED -> VersionValues.DISABLED;
			case CUSTOM -> this;
			case ONECONFIG -> OneConfigBridge.settings().<VersionSettings>map(settings -> settings).orElse(this);
		};
	}

	/**
	 * The settings the toggle key binding and the reset rules change: none in disabled mode, OneConfig's in OneConfig
	 * mode, and these otherwise.
	 */
	public Optional<EditableSettings> editable() {
		return switch (this.effectiveMode()) {
			case DISABLED -> Optional.empty();
			case CUSTOM -> Optional.of(this);
			case ONECONFIG -> Optional.of(OneConfigBridge.settings().orElse(this));
		};
	}

	@Override
	public boolean enabled() {
		return this.settings.enabled;
	}

	@Override
	public void setEnabled(final boolean enabled) {
		this.settings.enabled = enabled;
		this.save();
	}

	@Override
	public Choices choices() {
		return this.choices;
	}

	private static Choices readChoices(final Settings settings) {
		Map<Feature, GameVersion> versions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			FeatureSetting setting = settings.features.get(feature.id());
			if (setting != null && setting.version != null) {
				GameVersion.byId(setting.version).ifPresent(version -> versions.put(feature, version));
			}
		}
		return Choices.of(versions);
	}

	@Override
	public boolean followsServer(final Feature feature) {
		FeatureSetting setting = this.settings.features.get(feature.id());
		return setting == null || setting.followServer == null || setting.followServer;
	}

	@Override
	public boolean swingOnClicks() {
		return this.settings.swingOnClicks;
	}

	public void setSwingOnClicks(final boolean swingOnClicks) {
		this.settings.swingOnClicks = swingOnClicks;
		this.save();
	}

	public void setVersion(final Feature feature, final GameVersion version) {
		this.setting(feature).version = version.id();
		this.save();
	}

	public void setFollowServer(final Feature feature, final boolean followServer) {
		this.setting(feature).followServer = followServer;
		this.save();
	}

	/** Sets every feature to its version for {@code version}, as {@link Choices#preset} chooses it. */
	public void applyPreset(final GameVersion version) {
		Choices preset = Choices.preset(version);
		for (Feature feature : Features.ALL) {
			this.setting(feature).version = preset.get(feature).id();
		}
		this.save();
	}

	@Override
	public SceneRules sceneRules() {
		return this.sceneRules;
	}

	private static SceneRules readSceneRules(final Settings s) {
		return new SceneRules(s.singleplayerDefault, s.multiplayerDefault, s.resetOnWorldExit, s.resetOnGameExit,
				s.multiplayerMode, s.servers);
	}

	public void setSingleplayerDefault(final boolean singleplayerDefault) {
		this.settings.singleplayerDefault = singleplayerDefault;
		this.save();
	}

	public void setMultiplayerDefault(final boolean multiplayerDefault) {
		this.settings.multiplayerDefault = multiplayerDefault;
		this.save();
	}

	public void setResetOnWorldExit(final boolean resetOnWorldExit) {
		this.settings.resetOnWorldExit = resetOnWorldExit;
		this.save();
	}

	public void setResetOnGameExit(final boolean resetOnGameExit) {
		this.settings.resetOnGameExit = resetOnGameExit;
		this.save();
	}

	public MultiplayerMode multiplayerMode() {
		return this.settings.multiplayerMode;
	}

	public void setMultiplayerMode(final MultiplayerMode multiplayerMode) {
		this.settings.multiplayerMode = multiplayerMode;
		this.save();
	}

	/** The server list used by the whitelist and blacklist modes. */
	public List<String> servers() {
		return List.copyOf(this.settings.servers);
	}

	public void setServers(final List<String> servers) {
		this.settings.servers = new ArrayList<>(servers);
		this.settings.normalize();
		this.save();
	}

	private FeatureSetting setting(final Feature feature) {
		return this.settings.features.computeIfAbsent(feature.id(), id -> new FeatureSetting());
	}

	private void save() {
		this.choices = readChoices(this.settings);
		this.sceneRules = readSceneRules(this.settings);
		this.write();
		this.changeListener.run();
	}

	private void write() {
		try {
			Files.createDirectories(this.path.getParent());
			Files.writeString(this.path, GSON.toJson(this.settings));
		} catch (IOException e) {
			LOGGER.error("Failed to write config file {}", this.path, e);
		}
	}

	/**
	 * The serialized form. Field initializers are the defaults, which also apply to keys missing from the file.
	 */
	private static final class Settings {
		/** The mode the player chose, or {@code null} until then; Gson leaves it out of the file while it is. */
		private @Nullable ConfigMode mode;
		private boolean enabled = VersionValues.DEFAULTS.enabled();
		/**
		 * Each feature's setting by id. Features the mod no longer has are kept, so that their settings survive a
		 * downgrade.
		 */
		private Map<String, FeatureSetting> features = new LinkedHashMap<>();
		private boolean swingOnClicks = VersionValues.DEFAULTS.swingOnClicks();
		private boolean singleplayerDefault = SceneRules.DEFAULTS.singleplayerDefault();
		private boolean multiplayerDefault = SceneRules.DEFAULTS.multiplayerDefault();
		private boolean resetOnWorldExit = SceneRules.DEFAULTS.resetOnWorldExit();
		private boolean resetOnGameExit = SceneRules.DEFAULTS.resetOnGameExit();
		private MultiplayerMode multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
		private List<String> servers = new ArrayList<>(SceneRules.DEFAULTS.servers());

		/** The defaults, listing every feature. */
		private static Settings defaults() {
			Settings settings = new Settings();
			settings.normalize();
			return settings;
		}

		/**
		 * Replaces values Gson could not map (unknown multiplayer mode names, missing maps and lists), lists every
		 * feature, and tidies the server list. An unknown or missing configuration mode stays {@code null}, which
		 * counts as no choice; an unknown version stays in the file and counts as the current release.
		 */
		private void normalize() {
			if (this.multiplayerMode == null) {
				this.multiplayerMode = SceneRules.DEFAULTS.multiplayerMode();
			}
			Map<String, FeatureSetting> features = new LinkedHashMap<>();
			if (this.features != null) {
				this.features.forEach((id, setting) -> {
					if (id != null && setting != null) {
						features.put(id, setting);
					}
				});
			}
			for (Feature feature : Features.ALL) {
				features.computeIfAbsent(feature.id(), id -> new FeatureSetting());
			}
			this.features = features;
			List<String> entries = new ArrayList<>();
			if (this.servers != null) {
				for (String entry : this.servers) {
					if (entry != null && !entry.isBlank()) {
						entries.add(entry.trim());
					}
				}
			}
			this.servers = entries;
		}
	}

	/** One feature's setting. Field initializers are the defaults. */
	private static final class FeatureSetting {
		private @Nullable String version = GameVersion.CURRENT.id();
		private @Nullable Boolean followServer = true;
	}
}
