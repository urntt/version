package com.urntt.version.client.texture;

import com.urntt.version.VersionRules;
import com.urntt.version.client.mixin.texture.MinecraftProxyAccessor;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.repository.BuiltInPackSource;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.util.ARGB;
import org.jspecify.annotations.Nullable;

/**
 * Shows the blocks and items, the mobs, and the screens with the textures of 1.8.9 while the player wants that. The game
 * has to load its resources again for it, so a change only shows once the player has left the settings.
 */
public final class LegacyTextures {
	private static final String VANILLA_SCREENS = "net.minecraft.";
	/** The id of the pack with older textures that the game has built in. */
	private static final String PROGRAMMER_ART = "programmer_art";
	private static final Identifier WATER = Identifier.withDefaultNamespace("textures/block/water_still.png");
	/** The color of water in swamps, now and in 1.8.9, whose water is blue itself and keeps its color in other biomes. */
	private static final int SWAMP_WATER = 0x617B64;
	private static final int LEGACY_SWAMP_WATER = 0xE0FFAE;
	private static final int WHITE = 0xFFFFFF;
	private static final Set<Feature> ALL = Set.of(Features.BLOCK_ITEM_TEXTURES, Features.MOB_TEXTURES, Features.SCREEN_TEXTURES);

	/** What the game's resources look like: whose textures are older, and how many of the files that takes are there. */
	private record Look(Set<Feature> features, int files) {
		private static final Look CURRENT = new Look(Set.of(), 0);
	}

	private final Minecraft minecraft;
	private final LegacyFiles files;
	private volatile Look shown = Look.CURRENT;
	/** Whether the game uses the older texture at a location, for those that were asked about since it loaded its resources. */
	private final Map<Identifier, Boolean> used = new ConcurrentHashMap<>();

	LegacyTextures(final Minecraft minecraft, final LegacyFiles files) {
		this.minecraft = minecraft;
		this.files = files;
	}

	public static LegacyTextures create(final Minecraft minecraft) {
		LegacyFileList list = LegacyFileList.load();
		Path game = minecraft.gameDirectory.toPath();
		return new LegacyTextures(minecraft, new LegacyFiles(list, game, LocalGame.on(list.version(), game),
				() -> ((MinecraftProxyAccessor) minecraft).version$proxy()));
	}

	/** The files of 1.8.9 that it uses. */
	public LegacyFiles files() {
		return this.files;
	}

	private Look wanted() {
		Set<Feature> features = ALL.stream().filter(feature -> VersionRules.clientIs(feature, GameVersion.V1_8_9)).collect(Collectors.toSet());
		return features.isEmpty() ? Look.CURRENT : new Look(features, this.files.present());
	}

	/** Called whenever the game is about to load its resources from {@code packs}, for whatever reason. */
	public List<PackResources> withLegacyTextures(final List<PackResources> packs) {
		this.shown = this.wanted();
		if (this.shown.features().isEmpty()) {
			return packs;
		}
		Pack art = this.minecraft.getResourcePackRepository().getPack(PROGRAMMER_ART);
		List<PackResources> parts = art == null ? List.of() : art.open().toList().reversed();
		List<PackResources> all = new ArrayList<>(packs);
		// Right over the game's own, which has several parts, and below those of other mods and of the player.
		int vanilla = packs.stream().map(PackResources::packId).toList().lastIndexOf(BuiltInPackSource.VANILLA_ID);
		all.add(vanilla + 1, new LegacyTexturePack(this.shown.features(), parts, this.files));
		return List.copyOf(all);
	}

	/** Whether the older textures of {@code feature} are in use. */
	public boolean isShown(final Feature feature) {
		return this.shown.features().contains(feature);
	}

	/** Whether the game uses the older texture at {@code location}, and not that of another pack. */
	public boolean isShown(final Identifier location) {
		return !this.shown.features().isEmpty() && this.used.computeIfAbsent(location, key -> this.minecraft.getResourceManager()
				.getResource(key).filter(resource -> resource.sourcePackId().equals(LegacyTexturePack.ID)).isPresent());
	}

	/** Called when the packs that {@link #withLegacyTextures} returned are in use. */
	public void packsChanged() {
		this.used.clear();
	}

	/** The color that water gets in a biome, where that is {@code color} now. */
	public int waterColor(final int color) {
		if (!this.isShown(WATER)) {
			return color;
		}
		return ARGB.color(ARGB.alpha(color), ARGB.transparent(color) == SWAMP_WATER ? LEGACY_SWAMP_WATER : WHITE);
	}

	/** Loads the textures again once they have to change, and asks about the files that are missing for that. */
	public void tick() {
		Screen screen = this.minecraft.gui.screen();
		if (this.minecraft.gui.overlay() != null || !isVanilla(screen)) {
			return;
		}
		if (screen instanceof TitleScreen || screen instanceof PauseScreen) {
			Screen first = this.before(screen);
			if (first != screen) {
				this.minecraft.gui.setScreen(first);
				return;
			}
		}
		if (!this.isUpToDate()) {
			this.minecraft.reloadResourcePacks();
		}
	}

	/** Whether the game has loaded the textures that the player's choices ask for. */
	boolean isUpToDate() {
		return this.wanted().equals(this.shown);
	}

	/** Not in the settings, where the player may still change their mind, nor in other mods' screens, which may be OneConfig's. */
	private static boolean isVanilla(final @Nullable Screen screen) {
		return screen == null || screen.getClass().getName().startsWith(VANILLA_SCREENS);
	}

	/** The screen to show instead of {@code next}: first the question about the files, if there is one. */
	public @Nullable Screen before(final @Nullable Screen next) {
		if (this.wanted().features().isEmpty() || !this.files.shouldAsk()) {
			return next;
		}
		return new LegacyTexturesScreen(next, this.files).startIfAllowed();
	}
}
