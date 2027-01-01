package com.urntt.version.client.texture;

import java.net.Proxy;
import java.net.URI;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.client.Minecraft;

/** Test only: what the package keeps to itself. */
public final class LegacyTexturesAccess {
	private LegacyTexturesAccess() {
	}

	/**
	 * The files of 1.8.9 as the mod would find them in the game's folder {@code game}.
	 *
	 * @param launchers the folders launchers may keep their files in
	 * @param server where the files can be downloaded instead of Mojang's server, or {@code null}
	 */
	public static LegacyFiles files(final Path game, final Set<Path> launchers, final URI server) {
		LegacyFileList list = server == null ? LegacyFileList.load() : LegacyFileList.on(server);
		return new LegacyFiles(list, game, new LocalGame(list.version(), launchers), () -> Proxy.NO_PROXY);
	}

	public static LegacyTextures textures(final Minecraft minecraft, final LegacyFiles files) {
		return new LegacyTextures(minecraft, files);
	}

	public static boolean isUpToDate(final LegacyTextures textures) {
		return textures.isUpToDate();
	}

	public static boolean shouldAsk(final LegacyFiles files) {
		return files.shouldAsk();
	}

	public static boolean isAllowed(final LegacyFiles files) {
		return files.isAllowed();
	}

	/** How many requests it takes to download everything that is missing. */
	public static int requests(final LegacyFiles files) {
		return MojangServer.group(files.missing()).size();
	}

	/** Where launchers may keep their files on a system. */
	public static Collection<Path> folders(final Path game, final Path assets, final Path home, final String system, final String appData) {
		return List.copyOf(LocalGame.folders(game, assets, home, system, appData));
	}
}
