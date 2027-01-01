package com.urntt.version.client.texture;

import com.urntt.version.VersionMod;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jspecify.annotations.Nullable;

/**
 * The textures of 1.8.9 that the features in use show, as a resource pack right above the game's own. Most are in
 * Programmer Art, the pack with older textures that 26.4.1 has built in, and the rest in {@link LegacyPictures}. What
 * 1.8.9 did not have looks as in that pack too, because it is drawn in the same style.
 */
final class LegacyTexturePack implements PackResources {
	static final String ID = VersionMod.MOD_ID + "/legacy_textures";
	private static final PackLocationInfo LOCATION = new PackLocationInfo(ID, Component.literal("1.8.9"), PackSource.BUILT_IN, Optional.empty());
	private static final String TEXTURES = "textures/";
	private static final String PNG = ".png";
	/** The feature that shows what is in a folder. The first folder that fits counts. */
	private static final List<Map.Entry<String, Feature>> FOLDERS = List.of(
			Map.entry("models/block/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/block/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/item/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/painting/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/particle/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/armorstand/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/banner/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/boat/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/chest/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/conduit/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/enchantment/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/equipment/humanoid", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/equipment/wings/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/minecart/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/shield/", Features.BLOCK_ITEM_TEXTURES),
			Map.entry("textures/entity/", Features.MOB_TEXTURES),
			Map.entry("textures/gui/", Features.SCREEN_TEXTURES),
			Map.entry("textures/mob_effect/", Features.SCREEN_TEXTURES));

	private final Set<Feature> features;
	private final List<PackResources> art;
	private final LegacyFiles files;

	/** @param art the parts of Programmer Art, the one that counts more first */
	LegacyTexturePack(final Set<Feature> features, final List<PackResources> art, final LegacyFiles files) {
		this.features = features;
		this.art = art;
		this.files = files;
	}

	@Override
	public PackLocationInfo location() {
		return LOCATION;
	}

	@Override
	public Set<String> getNamespaces(final PackType type) {
		return type == PackType.CLIENT_RESOURCES ? Set.of(Identifier.DEFAULT_NAMESPACE) : Set.of();
	}

	@Override
	public @Nullable IoSupplier<InputStream> getRootResource(final String... path) {
		return null;
	}

	@Override
	public <T> @Nullable T getMetadataSection(final MetadataSectionType<T> type) {
		return null;
	}

	@Override
	public @Nullable IoSupplier<InputStream> getResource(final PackType type, final Identifier location) {
		if (type != PackType.CLIENT_RESOURCES || !location.getNamespace().equals(Identifier.DEFAULT_NAMESPACE)
				|| !this.isShown(location.getPath())) {
			return null;
		}
		String path = location.getPath();
		boolean isMetadata = path.endsWith(METADATA_EXTENSION);
		LegacyPicture picture = this.picture(isMetadata ? path.substring(0, path.length() - METADATA_EXTENSION.length()) : path);
		if (picture == null) {
			return this.fromArt(location);
		}
		if (isMetadata) {
			return picture.animation() == null ? null : this.fromArt(texture(picture.animation()).withSuffix(METADATA_EXTENSION));
		}
		return () -> new ByteArrayInputStream(this.read(picture));
	}

	private boolean isShown(final String path) {
		return FOLDERS.stream().filter(folder -> path.startsWith(folder.getKey())).findFirst()
				.filter(folder -> this.features.contains(folder.getValue())).isPresent();
	}

	/** What goes over Programmer Art's texture, or {@code null} if nothing does or something for it is missing. */
	private @Nullable LegacyPicture picture(final String path) {
		if (!path.startsWith(TEXTURES) || !path.endsWith(PNG)) {
			return null;
		}
		LegacyPicture picture = LegacyPictures.all().get(path.substring(TEXTURES.length(), path.length() - PNG.length()));
		return picture != null && picture.legacy().stream().allMatch(name -> this.files.find(name).isPresent())
				&& picture.art().stream().allMatch(name -> this.fromArt(texture(name)) != null) ? picture : null;
	}

	private static Identifier texture(final String name) {
		return Identifier.withDefaultNamespace(TEXTURES + name + PNG);
	}

	private @Nullable IoSupplier<InputStream> fromArt(final Identifier location) {
		for (PackResources part : this.art) {
			IoSupplier<InputStream> resource = part.getResource(PackType.CLIENT_RESOURCES, location);
			if (resource != null) {
				return resource;
			}
		}
		return null;
	}

	private byte[] read(final LegacyPicture picture) throws IOException {
		if (picture.painter() == null) {
			return this.files.find(picture.legacy().getFirst()).orElseThrow();
		}
		List<Picture> sources = new ArrayList<>();
		for (String name : picture.legacy()) {
			sources.add(Picture.read(new ByteArrayInputStream(this.files.find(name).orElseThrow())));
		}
		for (String name : picture.art()) {
			sources.add(Picture.read(this.fromArt(texture(name)).get()));
		}
		return picture.painter().paint(sources).toPng();
	}

	@Override
	public void listResources(final PackType type, final String namespace, final String directory, final ResourceOutput output) {
		if (type != PackType.CLIENT_RESOURCES || !namespace.equals(Identifier.DEFAULT_NAMESPACE)) {
			return;
		}
		for (PackResources part : this.art.reversed()) {
			part.listResources(type, namespace, directory, (location, resource) -> this.list(location, output));
		}
		LegacyPictures.all().keySet().stream().map(LegacyTexturePack::texture)
				.filter(location -> location.getPath().startsWith(directory + "/")).forEach(location -> this.list(location, output));
	}

	private void list(final Identifier location, final ResourceOutput output) {
		IoSupplier<InputStream> resource = this.getResource(PackType.CLIENT_RESOURCES, location);
		if (resource != null) {
			output.accept(location, resource);
		}
	}

	@Override
	public void close() {
		this.art.forEach(PackResources::close);
	}
}
