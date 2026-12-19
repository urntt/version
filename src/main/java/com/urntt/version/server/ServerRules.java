package com.urntt.version.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.urntt.version.VersionMod;
import com.urntt.version.feature.Choices;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.network.VersionNetworking;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.server.MinecraftServer;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The versions the running server applies, and suggests to clients with the mod.
 *
 * <p>A dedicated server keeps them in {@code config/version-server.json}, which is read when the server starts and
 * written on every change. An integrated server, in singleplayer and in worlds opened to LAN, follows its host: the
 * client part of the mod hands it an immutable snapshot of the host's effective versions through {@link #setHost}.
 */
public final class ServerRules {
	private static final Logger LOGGER = LoggerFactory.getLogger(VersionMod.MOD_ID);
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static volatile Supplier<Choices> host = () -> Choices.CURRENT;
	private static volatile @Nullable ServerRules current;

	private final MinecraftServer server;
	/** The settings file of a dedicated server, or {@code null} for an integrated server, which follows its host. */
	private final @Nullable Path path;
	private volatile Choices dedicated;

	private ServerRules(final MinecraftServer server, final @Nullable Path path, final Choices dedicated) {
		this.server = server;
		this.path = path;
		this.dedicated = dedicated;
	}

	/** The location of a dedicated server's settings file in the Fabric config directory. */
	public static Path defaultPath() {
		return FabricLoader.getInstance().getConfigDir().resolve(VersionMod.MOD_ID + "-server.json");
	}

	/**
	 * Installs the host's versions, which integrated servers follow. Only the client part of the mod calls this. The
	 * supplier is read on the server thread, so it must return an immutable snapshot.
	 */
	public static void setHost(final Supplier<Choices> hostVersions) {
		host = Objects.requireNonNull(hostVersions);
	}

	/** Called when a server starts. */
	public static void start(final MinecraftServer server) {
		current = server.isDedicatedServer()
				? new ServerRules(server, defaultPath(), read(defaultPath()))
				: new ServerRules(server, null, Choices.CURRENT);
	}

	/** Called when a server stops. */
	public static void stop(final MinecraftServer server) {
		current = null;
	}

	/** The rules of the running server, if one is running in this process. */
	public static Optional<ServerRules> current() {
		return Optional.ofNullable(current);
	}

	/** The version {@code feature} follows on the running server, or the current release if none is running. */
	public static GameVersion version(final Feature feature) {
		ServerRules rules = current;
		return rules == null ? GameVersion.CURRENT : rules.choices().get(feature);
	}

	/**
	 * Called by the client part of the mod when the host's versions change, so that the players of a LAN world receive
	 * the new suggestions.
	 */
	public static void hostChanged() {
		ServerRules rules = current;
		if (rules != null && rules.isHosted()) {
			rules.server.execute(() -> VersionNetworking.broadcastSuggestions(rules.server));
		}
	}

	/** Whether this server follows its host instead of its own settings file. */
	public boolean isHosted() {
		return this.path == null;
	}

	/** The versions this server applies. */
	public Choices choices() {
		return this.path == null ? host.get() : this.dedicated;
	}

	/**
	 * The versions this server suggests to clients: one for every feature whose kind is suggested, by id.
	 */
	public Map<String, String> suggestions() {
		Choices choices = this.choices();
		Map<String, String> suggestions = new LinkedHashMap<>();
		for (Feature feature : Features.ALL) {
			if (feature.kind().isSuggested()) {
				suggestions.put(feature.id(), choices.get(feature).id());
			}
		}
		return suggestions;
	}

	/**
	 * Sets the version of one feature on a dedicated server, saves it, and sends the new suggestions to every player.
	 *
	 * @return whether the version changed
	 * @throws IllegalStateException on an integrated server, which follows its host
	 */
	public boolean set(final Feature feature, final GameVersion version) {
		return this.change(this.requireDedicated().with(feature, version));
	}

	/** Sets every feature to {@code version} on a dedicated server, like {@link #set}. */
	public boolean preset(final GameVersion version) {
		return this.change(Choices.preset(version));
	}

	/**
	 * Reads a dedicated server's settings file again and sends the result to every player.
	 *
	 * @return whether the versions changed
	 */
	public boolean reload() {
		this.requireDedicated();
		Choices loaded = read(Objects.requireNonNull(this.path));
		boolean changed = !loaded.equals(this.dedicated);
		this.dedicated = loaded;
		VersionNetworking.broadcastSuggestions(this.server);
		return changed;
	}

	private Choices requireDedicated() {
		if (this.path == null) {
			throw new IllegalStateException("An integrated server follows its host's versions");
		}
		return this.dedicated;
	}

	private boolean change(final Choices choices) {
		this.requireDedicated();
		if (choices.equals(this.dedicated)) {
			return false;
		}
		this.dedicated = choices;
		write(Objects.requireNonNull(this.path), choices);
		VersionNetworking.broadcastSuggestions(this.server);
		return true;
	}

	/**
	 * Reads a dedicated server's settings. A missing file is created with every feature on the current release. An
	 * unreadable file falls back to the current release and is left untouched until the next change.
	 */
	static Choices read(final Path path) {
		if (Files.notExists(path)) {
			write(path, Choices.CURRENT);
			return Choices.CURRENT;
		}
		try {
			File file = GSON.fromJson(Files.readString(path), File.class);
			Choices choices = file == null || file.features == null ? Choices.CURRENT : Choices.fromIds(file.features);
			// Rewrite the file so that it lists every feature, including ones added since it was written.
			write(path, choices);
			return choices;
		} catch (IOException | JsonParseException e) {
			LOGGER.warn("Failed to read server settings {}, using the current release for every feature", path, e);
			return Choices.CURRENT;
		}
	}

	private static void write(final Path path, final Choices choices) {
		File file = new File();
		file.features = choices.toIds();
		try {
			Files.createDirectories(path.getParent());
			Files.writeString(path, GSON.toJson(file));
		} catch (IOException e) {
			LOGGER.error("Failed to write server settings {}", path, e);
		}
	}

	/** The serialized form: the version id of every feature, by feature id. */
	private static final class File {
		private @Nullable Map<String, String> features;
	}
}
