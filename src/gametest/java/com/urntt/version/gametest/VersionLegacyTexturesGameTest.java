package com.urntt.version.gametest;

import static com.urntt.version.gametest.TestSupport.LOGGER;
import static com.urntt.version.gametest.TestSupport.check;
import static com.urntt.version.gametest.TestSupport.setVersion;

import com.mojang.blaze3d.platform.NativeImage;
import com.sun.net.httpserver.HttpServer;
import com.urntt.version.client.VersionClient;
import com.urntt.version.client.config.SettingKeys;
import com.urntt.version.client.config.VersionConfigScreen;
import com.urntt.version.client.texture.LegacyFiles;
import com.urntt.version.client.texture.LegacyTextures;
import com.urntt.version.client.texture.LegacyTexturesAccess;
import com.urntt.version.client.texture.LegacyTexturesScreen;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.urntt.version.gametest.SpriteRecorder.Texture;
import com.urntt.version.gametest.mixin.SpriteContentsAccessor;
import com.urntt.version.gametest.mixin.VersionClientAccessor;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import java.util.zip.ZipFile;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.LogoRenderer;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.jspecify.annotations.Nullable;

/**
 * The textures of 1.8.9: the question about the files, where they come from, and that each texture looks like the one in
 * the real 1.8.9, which the build downloads.
 */
public final class VersionLegacyTexturesGameTest implements FabricClientGameTest {
	/** The system property with the path of the client of 1.8.9, which the build sets. */
	private static final String CLIENT_PROPERTY = "version.gametest.legacyClient";
	private static final String NAMES = "/legacy_textures.txt";
	private static final String TEXTS = "screen.version.legacy_textures.";
	private static final String TEXTURES = "textures/";
	private static final int FILES = 71;
	/** The real server may be out of reach for reasons outside the test. */
	private static final int DOWNLOAD_ATTEMPTS = 3;
	private static final int DOWNLOAD_TICKS = 1200;
	/** The colors of water in plains and swamps, which a player's own water texture still gets. */
	private static final int PLAINS_WATER = 0xFF3F76E4;
	private static final int SWAMP_WATER = 0xFF617B64;
	private static final int OWN_COLOR = 0xFFAA5500;
	private static final List<Feature> FEATURES = List.of(Features.BLOCK_ITEM_TEXTURES, Features.MOB_TEXTURES, Features.SCREEN_TEXTURES);

	/** A texture, and the one of 1.8.9 that it should look like, or the part of that one. */
	private record Name(Feature feature, Identifier location, String legacy, int @Nullable [] part) {
		private static Name parse(final String line) {
			String[] words = line.split(" ");
			Feature feature = FEATURES.stream().filter(candidate -> candidate.id().equals(words[0])).findFirst().orElseThrow();
			return new Name(feature, texture(words[1]), words[2],
					words.length == 3 ? null : Arrays.stream(words, 3, words.length).mapToInt(Integer::parseInt).toArray());
		}
	}

	private ClientGameTestContext context;
	private Path folder;
	private List<Name> names;
	private final Map<String, int[][]> legacy = new TreeMap<>();

	@Override
	public void runTest(final ClientGameTestContext testContext) {
		this.context = testContext;
		Path client = Path.of(Objects.requireNonNull(System.getProperty(CLIENT_PROPERTY), "the build should set the path of 1.8.9's client"));
		LegacyTextures own = testContext.computeOnClient(minecraft -> VersionClient.textures());
		TestSupport.resetConfig(testContext);
		this.waitForTextures();
		try {
			this.folder = Files.createTempDirectory("version-legacy-textures");
			this.readNames(client);
			checkFolders();
			this.checkQuestion();
			this.checkFailures();
			Path downloaded = this.folder.resolve("downloaded");
			this.checkDownload(downloaded);
			this.checkDamagedFiles(downloaded);
			this.checkInstalledCopies(client);
			this.checkTextures();
			this.checkTitle();
			this.checkPlayersPack();
			this.checkSettings();
			this.checkWorld();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} finally {
			testContext.runOnClient(minecraft -> VersionClientAccessor.versionTest$setTextures(own));
			TestSupport.resetConfig(testContext);
			testContext.setScreen(TitleScreen::new);
			this.waitForTextures();
		}
	}

	private static Identifier texture(final String name) {
		return Identifier.withDefaultNamespace(TEXTURES + name + ".png");
	}

	private void readNames(final Path client) throws IOException {
		try (InputStream stream = Objects.requireNonNull(VersionLegacyTexturesGameTest.class.getResourceAsStream(NAMES), NAMES);
				ZipFile jar = new ZipFile(client.toFile())) {
			this.names = new String(stream.readAllBytes(), StandardCharsets.UTF_8).lines().filter(line -> !line.startsWith("#")).map(Name::parse)
					.toList();
			for (Name name : this.names) {
				if (!this.legacy.containsKey(name.legacy())) {
					try (InputStream picture = jar.getInputStream(jar.getEntry("assets/minecraft/textures/" + name.legacy() + ".png"))) {
						this.legacy.put(name.legacy(), pixels(picture));
					}
				}
			}
		}
	}

	/** The colors of a picture, row by row. The colors of transparent pixels do not count. */
	private static int[][] pixels(final InputStream stream) throws IOException {
		try (NativeImage image = NativeImage.read(stream)) {
			return pixels(image);
		}
	}

	private static int[][] pixels(final NativeImage image) {
		return IntStream.range(0, image.getHeight()).mapToObj(y -> IntStream.range(0, image.getWidth()).map(x -> {
			int color = image.getPixel(x, y);
			return color >>> 24 == 0 ? 0 : color;
		}).toArray()).toArray(int[][]::new);
	}

	private static int[][] part(final int[][] picture, final int @Nullable [] part) {
		return part == null ? picture : IntStream.range(part[1], part[1] + part[3])
				.mapToObj(y -> Arrays.copyOfRange(picture[y], part[0], part[0] + part[2])).toArray(int[][]::new);
	}

	/** Waits until the game has loaded the textures that the settings ask for. */
	private void waitForTextures() {
		this.context.waitTick();
		this.context.waitFor(client -> client.gui.overlay() == null && LegacyTexturesAccess.isUpToDate(VersionClient.textures()), 1200);
	}

	/** Lets the game use {@code files} as if it had just been started. */
	private LegacyFiles use(final LegacyFiles files) {
		this.context.runOnClient(client -> VersionClientAccessor.versionTest$setTextures(LegacyTexturesAccess.textures(client, files)));
		return files;
	}

	private void choose(final GameVersion version, final Feature... features) {
		for (Feature feature : features) {
			setVersion(this.context, feature, version);
		}
	}

	private static void checkFolders() {
		Path game = Path.of("/games/one");
		Path home = Path.of("/home/someone");
		checkFolders(game, null, home, "Linux", null, "[/games/one, /home/someone/.minecraft]");
		checkFolders(game, null, home, "Mac OS X", null, "[/games/one, /home/someone/Library/Application Support/minecraft]");
		checkFolders(game, Path.of("/launcher/assets"), home, "Windows 11", "/home/someone/AppData/Roaming",
				"[/launcher, /games/one, /home/someone/AppData/Roaming/.minecraft]");
	}

	private static void checkFolders(final Path game, final @Nullable Path assets, final Path home, final String system,
			final @Nullable String appData, final String expected) {
		String folders = LegacyTexturesAccess.folders(game, assets, home, system, appData).toString();
		check(folders.equals(expected), "on " + system + ", launchers should be looked for in " + expected + ", was " + folders);
	}

	/** The title screen asks once a feature needs the files; the answer is kept, and putting it off lasts for the session. */
	private void checkQuestion() {
		Path game = this.folder.resolve("question");
		LegacyFiles files = this.use(LegacyTexturesAccess.files(game, Set.of(), null));
		check(files.present() == 0 && files.total() == FILES, "none of the " + FILES + " files should be there, was " + files.present() + " of "
				+ files.total());
		this.context.setScreen(TitleScreen::new);
		this.context.waitTicks(3);
		this.checkScreen(TitleScreen.class, "nothing should ask while every feature behaves like 26.4.1");

		this.choose(GameVersion.V1_8_9, Features.SCREEN_TEXTURES);
		this.context.waitForScreen(LegacyTexturesScreen.class);
		String text = this.text();
		LOGGER.info("The question is: {}", text);
		check(text.contains(" " + FILES + " of them") && text.contains("(378 KB)"), "the question should name the number and size of the files, was " + text);
		this.context.takeScreenshot("version-legacy-textures-question");
		check(!LegacyTexturesAccess.isAllowed(files), "nothing should be allowed before the answer");
		this.close();
		this.context.waitForScreen(TitleScreen.class);
		this.waitForTextures();
		this.context.waitTicks(3);
		this.checkScreen(TitleScreen.class, "a player who put it off should not be asked again before the game starts again");
		check(this.isLegacy("mob_effect/speed"), "without the files, the textures of Programmer Art should still be used");
		check(!this.isLegacy("gui/title/minecraft"), "without the files, the title should stay as it is");
		this.checkTitleParts(false, "without its texture");

		this.use(LegacyTexturesAccess.files(game, Set.of(), null));
		this.context.waitForScreen(LegacyTexturesScreen.class);
		this.context.clickScreenButton(TEXTS + "decline");
		this.context.waitForScreen(TitleScreen.class);
		this.use(LegacyTexturesAccess.files(game, Set.of(), null));
		this.context.waitTicks(3);
		this.waitForTextures();
		this.checkScreen(TitleScreen.class, "the answer should be kept");
	}

	private void checkFailures() throws IOException {
		HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		int[] status = {HttpURLConnection.HTTP_NOT_FOUND};
		server.createContext("/", exchange -> {
			String[] range = exchange.getRequestHeaders().getFirst("Range").replace("bytes=", "").split("-");
			int length = Integer.parseInt(range[1]) - Integer.parseInt(range[0]) + 1;
			try (exchange) {
				exchange.sendResponseHeaders(status[0], length);
				exchange.getResponseBody().write(new byte[length]);
			}
		});
		server.start();
		LogWatch.expect("^Could not download the textures of 1\\.8\\.9 .*status 404");
		LogWatch.expect("^Could not download the textures of 1\\.8\\.9 .*(is damaged|DataFormatException)");
		try {
			LegacyFiles files = LegacyTexturesAccess.files(this.folder.resolve("failures"), Set.of(),
					URI.create("http://" + server.getAddress().getAddress().getHostAddress() + ":" + server.getAddress().getPort() + "/client.jar"));
			files.allow(true);
			this.use(files);
			// The player has allowed downloads before, so nothing asks.
			this.waitForText("answered with the status 404");
			this.context.takeScreenshot("version-legacy-textures-failed");
			status[0] = HttpURLConnection.HTTP_PARTIAL;
			this.context.clickScreenButton(TEXTS + "retry");
			this.waitForText("is damaged");
			check(files.present() == 0, "damaged files should not count, but " + files.present() + " did");
			this.close();
			this.context.waitForScreen(TitleScreen.class);
		} finally {
			server.stop(0);
		}
	}

	/** Downloads the real files from the real server. */
	private void checkDownload(final Path game) throws IOException {
		LegacyFiles files = LegacyTexturesAccess.files(game, Set.of(), null);
		int requests = LegacyTexturesAccess.requests(files);
		LOGGER.info("The {} files take {} requests", files.total(), requests);
		check(requests < files.total() / 2, "files next to each other should come together, but they take " + requests + " requests");
		this.use(files);
		this.context.waitForScreen(LegacyTexturesScreen.class);
		this.context.clickScreenButton(TEXTS + "download");
		check(LegacyTexturesAccess.isAllowed(files), "the answer should be saved");
		for (int attempt = 1; ; attempt++) {
			this.context.waitFor(client -> !(client.gui.screen() instanceof LegacyTexturesScreen) || button(client, TEXTS + "retry") != null,
					DOWNLOAD_TICKS);
			if (files.present() == files.total()) {
				break;
			}
			check(attempt < DOWNLOAD_ATTEMPTS, "the download should work, but: " + this.text());
			this.context.clickScreenButton(TEXTS + "retry");
		}
		this.context.waitForScreen(TitleScreen.class);
		this.waitForTextures();
		try (Stream<Path> saved = Files.walk(game)) {
			long pictures = saved.filter(path -> path.toString().endsWith(".png")).count();
			check(pictures == FILES, "all " + FILES + " files should be saved, were " + pictures);
		}
		check(this.isLegacy("gui/title/minecraft"), "the textures should be loaded again after the download");
	}

	private void checkDamagedFiles(final Path game) throws IOException {
		LegacyFiles again = LegacyTexturesAccess.files(game, Set.of(), null);
		check(again.present() == FILES, "the saved files should be there after a restart, were " + again.present());
		Path saved = game.resolve("legacy-textures/1.8.9/gui/title/minecraft.png");
		byte[] content = Files.readAllBytes(saved);
		Files.write(saved, new byte[content.length]);
		check(LegacyTexturesAccess.files(game, Set.of(), null).present() == FILES - 1, "a damaged file should count as missing");
		Files.write(saved, content);
		this.use(LegacyTexturesAccess.files(game, Set.of(), null));
		this.waitForTextures();
	}

	/** Takes the files from a copy of 1.8.9 that a launcher has installed. */
	private void checkInstalledCopies(final Path client) throws IOException {
		for (String place : List.of("versions/1.8.9/1.8.9.jar", "libraries/com/mojang/minecraft/1.8.9/minecraft-1.8.9-client.jar")) {
			Path copies = this.folder.resolve("copies-" + place.length());
			Path jar = copies.resolve("launcher").resolve(place);
			Files.createDirectories(jar.getParent());
			Files.write(jar, new byte[1000]);
			check(LegacyTexturesAccess.files(copies.resolve("game"), Set.of(copies.resolve("launcher")), null).present() == 0,
					"a damaged copy should not give files");
			Files.copy(client, jar, StandardCopyOption.REPLACE_EXISTING);
			int present = LegacyTexturesAccess.files(copies.resolve("game"), Set.of(copies.resolve("launcher")), null).present();
			check(present == FILES, "every file should come from " + place + ", but " + present + " did");
			Files.delete(jar);
			check(LegacyTexturesAccess.files(copies.resolve("game"), Set.of(copies.resolve("launcher")), null).present() == FILES,
					"the files should stay when 1.8.9 is removed");
		}
	}

	/** Each feature changes its own textures, which then look like those of the real 1.8.9. */
	private void checkTextures() {
		this.choose(GameVersion.CURRENT, FEATURES.toArray(Feature[]::new));
		for (Feature feature : FEATURES) {
			this.choose(GameVersion.V1_8_9, feature);
			this.waitForTextures();
			this.checkLooks(Set.of(feature));
			this.choose(GameVersion.CURRENT, feature);
		}
		this.waitForTextures();
		this.checkLooks(Set.of());
		this.choose(GameVersion.V1_8_9, FEATURES.toArray(Feature[]::new));
		this.waitForTextures();
		this.checkLooks(Set.copyOf(FEATURES));
		this.checkPaintedTextures();
		for (String water : List.of("block/water_still", "block/water_flow", "block/water_overlay")) {
			check(this.isAnimated(water), water + " should be animated");
		}
		check(!this.isAnimated("block/command_block_front"), "1.8.9's command blocks should stand still");
	}

	private void checkLooks(final Set<Feature> older) {
		List<String> wrong = this.context.computeOnClient(client -> this.names.stream().filter(name -> {
			int[][] expected = older.contains(name.feature()) ? part(this.legacy.get(name.legacy()), name.part())
					: read(client.getVanillaPackResources().fullResources().getResource(PackType.CLIENT_RESOURCES, name.location()));
			return !Arrays.deepEquals(used(client, name.location()), expected) || !Arrays.deepEquals(sprite(client, name.location()), expected);
		}).map(name -> name.location().getPath()).toList());
		LOGGER.info("With the older {}, {} of {} textures look wrong", older, wrong.size(), this.names.size());
		check(wrong.isEmpty(), "with the older " + older + ", these look wrong: " + wrong.stream().limit(10).toList());
	}

	private static int[][] read(final @Nullable IoSupplier<InputStream> resource) {
		try (InputStream stream = Objects.requireNonNull(resource, "no such texture").get()) {
			return pixels(stream);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The texture that the game finds at {@code location}. */
	private static int[][] used(final Minecraft client, final Identifier location) {
		try (InputStream stream = client.getResourceManager().open(location)) {
			return pixels(stream);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** The texture on the atlas that the game draws it from, or as {@link #used} finds it if it is on none. */
	private static int[][] sprite(final Minecraft client, final Identifier location) {
		String name = location.getPath().substring(TEXTURES.length(), location.getPath().length() - ".png".length());
		Map<String, Identifier> atlases = Map.of("block/", AtlasIds.BLOCKS, "item/", AtlasIds.ITEMS, "gui/sprites/", AtlasIds.GUI, "mob_effect/",
				AtlasIds.GUI, "particle/", AtlasIds.PARTICLES, "painting/", AtlasIds.PAINTINGS);
		for (Map.Entry<String, Identifier> folder : atlases.entrySet()) {
			if (name.startsWith(folder.getKey())) {
				TextureAtlas atlas = client.getAtlasManager().getAtlasOrThrow(folder.getValue());
				TextureAtlasSprite sprite = atlas.getSprite(Identifier.withDefaultNamespace(
						folder.getKey().equals("mob_effect/") ? name : name.substring(folder.getKey().equals("gui/sprites/") || folder.getKey().equals("particle/")
								|| folder.getKey().equals("painting/") ? folder.getKey().length() : 0)));
				return sprite == atlas.missingSprite() ? used(client, location) : pixels(((SpriteContentsAccessor) sprite.contents()).versionTest$image());
			}
		}
		return used(client, location);
	}

	/** Those that the mod puts together from 1.8.9's, which other models use. */
	private void checkPaintedTextures() {
		int[][] line = this.look("block/redstone_dust_line0");
		int[][] bed = this.look("block/red_bed_head_up");
		int[][] foot = this.look("block/red_bed_foot_east");
		int[][] farmer = this.look("entity/villager/profession/fisherman");
		int[][] legacyLine = this.legacyLook("blocks/redstone_dust_line");
		int[][] legacyBed = this.legacyLook("blocks/bed_head_top");
		int[][] legacyFoot = this.legacyLook("blocks/bed_feet_side");
		int[][] legacyFarmer = this.legacyLook("entity/villager/farmer");
		for (int y = 0; y < 16; y++) {
			for (int x = 0; x < 16; x++) {
				check(line[y][x] == legacyLine[15 - x][y], "the line of redstone dust should be turned, but is wrong at " + x + ", " + y);
				check(bed[y][x] == legacyBed[15 - x][15 - y], "the top of a bed should be turned, but is wrong at " + x + ", " + y);
				check(legacyFoot[y][x] == 0 || foot[y][x] == legacyFoot[y][x], "the side of a bed is wrong at " + x + ", " + y);
			}
		}
		for (int y = 0; y < 64; y++) {
			for (int x = 0; x < 64; x++) {
				boolean isHat = x >= 32 && y < 18 || x >= 30 && y >= 47;
				check(farmer[y][x] == (isHat ? 0 : legacyFarmer[y][x]), "the fisherman should look like 1.8.9's farmer, but is wrong at " + x + ", " + y);
			}
		}
		for (String empty : List.of("entity/villager/type/desert", "entity/villager/profession_level/gold", "entity/zombie_villager/profession/farmer")) {
			check(Arrays.stream(this.look(empty)).flatMapToInt(Arrays::stream).allMatch(color -> color == 0), empty + " should be empty");
		}
		int[][] steve = this.look("entity/player/slim/steve");
		int[][] wide = this.look("entity/player/wide/steve");
		// Where the front of the right arm starts and ends, and what the face looks like.
		check(steve[25][44] == wide[25][44] && steve[25][46] == wide[25][46] && steve[25][47] == wide[25][48] && steve[10][10] == wide[10][10],
				"Steve with thin arms should lack one column of pixels");
	}

	private int[][] look(final String name) {
		return this.context.computeOnClient(client -> used(client, texture(name)));
	}

	private int[][] legacyLook(final String name) {
		try (ZipFile jar = new ZipFile(System.getProperty(CLIENT_PROPERTY));
				InputStream stream = jar.getInputStream(jar.getEntry("assets/minecraft/textures/" + name + ".png"))) {
			return pixels(stream);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private boolean isLegacy(final String name) {
		return this.context.computeOnClient(client -> VersionClient.textures().isShown(texture(name)));
	}

	private boolean isAnimated(final String name) {
		return this.context.computeOnClient(client -> {
			try {
				return client.getResourceManager().getResourceOrThrow(texture(name)).metadata().getSection(AnimationMetadataSection.TYPE).isPresent();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		});
	}

	private void checkTitle() {
		this.checkTitleParts(true, "with its texture");
		this.context.takeScreenshot("version-legacy-textures-title");
		for (String face : List.of("0", "1", "2", "3", "4", "5")) {
			int[][] picture = this.look("gui/title/background/panorama_" + face);
			check(picture.length == 256 && picture[0].length == 256, "1.8.9's landscape should have 256 by 256 pixels, was " + picture.length);
		}
		this.choose(GameVersion.CURRENT, Features.SCREEN_TEXTURES);
		this.waitForTextures();
		this.checkTitleParts(false, "in 26.4.1");
		this.choose(GameVersion.V1_8_9, Features.SCREEN_TEXTURES);
		this.waitForTextures();
	}

	/** What the title consists of: where it is from the middle of the screen, and which part of the texture it shows. */
	private void checkTitleParts(final boolean older, final String what) {
		SpriteRecorder.clear();
		this.context.waitTicks(2);
		int middle = this.context.computeOnClient(client -> client.getWindow().getGuiScaledWidth() / 2);
		String parts = SpriteRecorder.drawnTextures("textures/gui/title/").stream()
				.filter(part -> !part.id().getPath().contains("/background/")).map(part -> describe(part, middle)).sorted()
				.collect(Collectors.joining("; "));
		String expected = older ? "minecraft -137 30 18 74 from 0 0 to 155 44; minecraft 18 30 173 74 from 0 45 to 155 89"
				: "edition -64 67 64 81 from 0 0 to 256 224; minecraft -128 30 128 74 from 0 0 to 256 176";
		LOGGER.info("The title {}: {}", what, parts);
		check(parts.equals(expected), what + ", the title should be: " + expected + ", was: " + parts);
	}

	private static String describe(final Texture part, final int middle) {
		String path = part.id().getPath();
		return String.format(Locale.ROOT, "%s %d %d %d %d from %.0f %.0f to %.0f %.0f", path.substring(path.lastIndexOf('/') + 1, path.length() - 4),
				part.x0() - middle, part.y0(), part.x1() - middle, part.y1(), part.u0() * 256, part.v0() * 256, part.u1() * 256, part.v1() * 256);
	}

	/** The packs that the player has chosen go over the older textures, and their water still gets the biome's color. */
	private void checkPlayersPack() throws IOException {
		Path pack = this.context.computeOnClient(Minecraft::getResourcePackDirectory).resolve("version-test");
		Path textures = pack.resolve("assets/minecraft/textures");
		try (NativeImage picture = new NativeImage(16, 16, false)) {
			picture.fillRect(0, 0, 16, 16, OWN_COLOR);
			for (String name : List.of("item/apple", "block/water_still", "gui/title/minecraft")) {
				Path file = textures.resolve(name + ".png");
				Files.createDirectories(file.getParent());
				picture.writeToFile(file);
			}
		}
		Files.writeString(pack.resolve("pack.mcmeta"), "{\"pack\": {\"description\": \"test\", \"min_format\": 1, \"max_format\": 9999}}");
		int plains = this.context.computeOnClient(client -> VersionClient.textures().waterColor(PLAINS_WATER));
		check(plains == 0xFFFFFFFF, "1.8.9's water should keep its color, was " + Integer.toHexString(plains));
		int swamp = this.context.computeOnClient(client -> VersionClient.textures().waterColor(SWAMP_WATER));
		check(swamp == 0xFFE0FFAE, "1.8.9's water should be greener in swamps, was " + Integer.toHexString(swamp));
		try {
			this.select(true);
			check(this.look("item/apple")[8][8] == OWN_COLOR, "the apple should be that of the player's pack");
			check(this.isLegacy("item/bread"), "what the player's pack does not have should still be older");
			plains = this.context.computeOnClient(client -> VersionClient.textures().waterColor(PLAINS_WATER));
			check(plains == PLAINS_WATER, "the water of the player's pack should get the biome's color, was " + Integer.toHexString(plains));
			check(!this.context.computeOnClient(client -> VersionClient.textures().isShown(LogoRenderer.MINECRAFT_LOGO)),
					"the title of the player's pack should be drawn as in 26.4.1");
		} finally {
			this.select(false);
			try (Stream<Path> files = Files.walk(pack)) {
				for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
					Files.delete(file);
				}
			}
		}
		check(this.isLegacy("item/apple"), "the apple should be older again");
	}

	private void select(final boolean selected) {
		this.context.runOnClient(client -> {
			PackRepository repository = client.getResourcePackRepository();
			repository.reload();
			List<String> packs = new ArrayList<>(repository.getSelectedIds());
			packs.remove("file/version-test");
			if (selected) {
				packs.add("file/version-test");
			}
			repository.setSelected(packs);
			check(!selected || repository.getSelectedIds().contains("file/version-test"), "the pack should be selected");
			client.reloadResourcePacks();
		});
		this.waitForTextures();
	}

	/** The textures change when the player leaves the settings, which show how many files are there. */
	private void checkSettings() {
		this.context.setScreen(() -> new VersionConfigScreen(new TitleScreen()));
		this.context.waitTicks(2);
		String caption = this.context.computeOnClient(client -> button(client, SettingKeys.LEGACY_TEXTURES).getMessage().getString());
		check(caption.contains(FILES + "/" + FILES), "the settings should show that all files are there, was " + caption);
		this.context.runOnClient(client -> button(client, SettingKeys.LEGACY_TEXTURES).onPress(new MouseButtonInfo(0, 0)));
		this.context.waitForScreen(LegacyTexturesScreen.class);
		String text = this.text();
		check(text.contains("All " + FILES + " textures"), "the screen should say that all files are there, was " + text);
		this.context.takeScreenshot("version-legacy-textures-complete");
		this.close();
		this.context.waitForScreen(VersionConfigScreen.class);

		this.choose(GameVersion.CURRENT, Features.SCREEN_TEXTURES);
		this.context.waitTicks(5);
		check(this.isLegacy("gui/title/minecraft"), "nothing should be loaded while the settings are open");
		this.close();
		this.context.waitForScreen(TitleScreen.class);
		this.waitForTextures();
		check(!this.isLegacy("gui/title/minecraft"), "the textures should change after the settings are closed");
		this.choose(GameVersion.V1_8_9, Features.SCREEN_TEXTURES);
		this.waitForTextures();
	}

	private void checkWorld() {
		try (TestSingleplayerContext singleplayer = this.context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			TestServerContext server = singleplayer.getServer();
			BlockPos feet = TestSupport.feet(this.context);
			server.runCommand("gamerule spawn_mobs false");
			this.build(server, feet);
			this.checkWaterColors("ffffff ffffff e0ffae", true);
			this.checkSkins("wide/steve slim/alex wide/steve slim/alex");
			this.context.waitTicks(20);
			this.context.takeScreenshot("version-legacy-textures-world");

			this.choose(GameVersion.CURRENT, FEATURES.toArray(Feature[]::new));
			this.waitForTextures();
			this.checkWaterColors("3f76e4 43d5ee 617b64", false);
			this.checkSkins("slim/alex slim/ari slim/efe slim/kai");
			singleplayer.getConnection().waitForChunksRender();
			this.context.takeScreenshot("version-current-textures-world");

			// The pause menu asks too, for a feature that was chosen on the way.
			this.use(LegacyTexturesAccess.files(this.folder.resolve("world"), Set.of(), null));
			this.choose(GameVersion.V1_8_9, Features.MOB_TEXTURES);
			this.context.waitTicks(3);
			check(this.context.computeOnClient(client -> client.gui.screen() == null), "nothing should ask while the player plays");
			this.waitForTextures();
			this.context.setScreen(() -> new PauseScreen(true));
			this.context.waitForScreen(LegacyTexturesScreen.class);
			this.close();
			this.context.waitForScreen(PauseScreen.class);
			this.context.setScreen(() -> null);
			this.choose(GameVersion.CURRENT, Features.MOB_TEXTURES);
			this.waitForTextures();
		}
	}

	/** A row of blocks and mobs that look different, for the screenshots. */
	private void build(final TestServerContext server, final BlockPos feet) {
		int x = feet.getX();
		int y = feet.getY();
		int z = feet.getZ() + 6;
		server.runCommand("time set 6000");
		List<String> blocks = List.of("red_bed[part=foot,facing=south]", "white_wool", "red_wool", "cauldron", "crafting_table", "glass", "water", "redstone_wire",
				"redstone_wire", "birch_door[half=lower]", "command_block", "oak_planks", "cobblestone");
		for (int index = 0; index < blocks.size(); index++) {
			server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d %s strict", x - 6 + index, y, z, blocks.get(index)));
		}
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d red_bed[part=head,facing=south] strict", x - 6, y, z + 1));
		server.runCommand(String.format(Locale.ROOT, "setblock %d %d %d birch_door[half=upper] strict", x + 3, y + 1, z));
		List<String> mobs = List.of("villager", "skeleton", "chicken", "mooshroom", "cow", "pig", "zombie_villager", "creeper");
		for (int index = 0; index < mobs.size(); index++) {
			server.runCommand(String.format(Locale.ROOT, "summon %s %d %d %d {NoAI:1b,Rotation:[180f,0f],VillagerData:{profession:librarian,level:2,type:desert}}",
					mobs.get(index), x - 5 + index * 2, y, z - 2));
		}
		server.runCommand(String.format(Locale.ROOT, "tp @a %d %d %d 0 15", x, y + 1, z - 7));
		this.context.waitTicks(20);
	}

	/** The color of water in plains, warm oceans, and swamps. */
	private void checkWaterColors(final String expected, final boolean older) {
		String colors = this.context.computeOnClient(client -> Stream.of(Biomes.PLAINS, Biomes.WARM_OCEAN, Biomes.SWAMP)
				.map(biome -> Integer.toHexString(water(client, biome) & 0xFFFFFF)).collect(Collectors.joining(" ")));
		check(colors.equals(expected), (older ? "1.8.9's" : "26.4.1's") + " water should have the colors " + expected + ", was " + colors);
	}

	private static int water(final Minecraft client, final ResourceKey<Biome> biome) {
		return client.level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(biome).value().getWaterColor();
	}

	/** The skins of four players without one of their own. */
	private void checkSkins(final String expected) {
		String skins = this.context.computeOnClient(client -> IntStream.range(0, 4).mapToObj(number -> {
			PlayerSkin skin = DefaultPlayerSkin.get(new UUID(0, number));
			String path = skin.body().texturePath().getPath();
			String name = path.substring("textures/entity/player/".length(), path.length() - ".png".length());
			check(name.startsWith(skin.model().name().toLowerCase(Locale.ROOT)), "the model should fit " + name + ", was " + skin.model());
			return name;
		}).collect(Collectors.joining(" ")));
		LOGGER.info("Default skins: {}", skins);
		check(skins.equals(expected), "players should have the skins " + expected + ", was " + skins);
	}

	private void checkScreen(final Class<? extends Screen> expected, final String message) {
		check(this.context.computeOnClient(client -> expected.isInstance(client.gui.screen())), message);
	}

	private void close() {
		this.context.runOnClient(client -> client.gui.screen().onClose());
		this.context.waitTick();
	}

	private void waitForText(final String part) {
		this.context.waitFor(client -> client.gui.screen() instanceof LegacyTexturesScreen && text(client).contains(part), 400);
	}

	private String text() {
		return this.context.computeOnClient(VersionLegacyTexturesGameTest::text);
	}

	private static String text(final Minecraft client) {
		return widgets(client).stream().map(widget -> widget.getMessage().getString()).collect(Collectors.joining(" | "));
	}

	private static @Nullable Button button(final Minecraft client, final String key) {
		Predicate<Component> hasKey = text -> text.getContents() instanceof TranslatableContents contents && contents.getKey().equals(key);
		return (Button) widgets(client).stream().filter(widget -> widget instanceof Button && hasKey.test(widget.getMessage())).findFirst().orElse(null);
	}

	private static List<AbstractWidget> widgets(final Minecraft client) {
		List<AbstractWidget> widgets = new ArrayList<>();
		collect(client.gui.screen().children(), widgets);
		return widgets;
	}

	private static void collect(final List<? extends GuiEventListener> listeners, final List<AbstractWidget> widgets) {
		for (GuiEventListener listener : listeners) {
			if (listener instanceof AbstractWidget widget) {
				widgets.add(widget);
			}
			if (listener instanceof ContainerEventHandler container) {
				collect(container.children(), widgets);
			}
		}
	}
}
