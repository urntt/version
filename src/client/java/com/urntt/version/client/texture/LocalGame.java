package com.urntt.version.client.texture;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

/** The player's own copy of 1.8.9's client, if a launcher has installed it on this computer. */
final class LocalGame {
	private static final String ASSETS_ARGUMENT = "--assetsDir";

	private final List<Path> jars;

	/** @param folders the folders launchers may keep their files in */
	LocalGame(final String version, final Set<Path> folders) {
		// The official launcher, and then Prism Launcher and MultiMC.
		this.jars = folders.stream().<Path>mapMulti((folder, jars) -> {
			jars.accept(folder.resolve("versions").resolve(version).resolve(version + ".jar"));
			jars.accept(folder.resolve("libraries/com/mojang/minecraft").resolve(version).resolve("minecraft-" + version + "-client.jar"));
		}).toList();
	}

	/** Looks where launchers keep their files on this computer, as far as the game can tell. */
	static LocalGame on(final String version, final Path game) {
		return new LocalGame(version, folders(game, launcherAssets(), Path.of(System.getProperty("user.home")),
				System.getProperty("os.name"), System.getenv("APPDATA")));
	}

	/** The folder with the sounds that the launcher started the game with. */
	private static @Nullable Path launcherAssets() {
		List<String> arguments = List.of(FabricLoader.getInstance().getLaunchArguments(true));
		int name = arguments.indexOf(ASSETS_ARGUMENT);
		return name >= 0 && name + 1 < arguments.size() ? Path.of(arguments.get(name + 1)) : null;
	}

	/**
	 * Where launchers may keep their files: beside the folder with the sounds, in this game's folder, and where the
	 * official launcher keeps them on this system.
	 */
	static Set<Path> folders(final Path game, final @Nullable Path assets, final Path home, final String system, final @Nullable String appData) {
		Set<Path> folders = new LinkedHashSet<>();
		Path beside = assets == null ? null : assets.toAbsolutePath().normalize().getParent();
		if (beside != null) {
			folders.add(beside);
		}
		folders.add(game.toAbsolutePath().normalize());
		String name = system.toLowerCase(Locale.ROOT);
		if (name.contains("win")) {
			if (appData != null) {
				folders.add(Path.of(appData, ".minecraft"));
			}
		} else if (name.contains("mac")) {
			folders.add(home.resolve("Library/Application Support/minecraft"));
		} else {
			folders.add(home.resolve(".minecraft"));
		}
		return folders;
	}

	/** Those of {@code files} that the first copy of the game with any of them has. */
	Map<LegacyFile, byte[]> find(final List<LegacyFile> files) {
		for (Path jar : this.jars) {
			if (Files.isRegularFile(jar)) {
				try (ZipFile zip = new ZipFile(jar.toFile())) {
					Map<LegacyFile, byte[]> found = new HashMap<>();
					for (LegacyFile file : files) {
						read(zip, file).ifPresent(content -> found.put(file, content));
					}
					if (!found.isEmpty()) {
						return found;
					}
				} catch (IOException e) {
					// A launcher may be writing it right now; the files count as not there.
					continue;
				}
			}
		}
		return Map.of();
	}

	private static Optional<byte[]> read(final ZipFile zip, final LegacyFile file) throws IOException {
		ZipEntry entry = zip.getEntry(file.jarEntry());
		if (entry == null) {
			return Optional.empty();
		}
		try (InputStream stream = zip.getInputStream(entry)) {
			return Optional.of(stream.readAllBytes()).filter(file::matches);
		}
	}
}
