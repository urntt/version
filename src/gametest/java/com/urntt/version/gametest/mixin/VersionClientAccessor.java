package com.urntt.version.gametest.mixin;

import com.urntt.version.client.VersionClient;
import com.urntt.version.client.texture.LegacyTextures;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: lets the game use textures from another folder. */
@Mixin(VersionClient.class)
public interface VersionClientAccessor {
	@Accessor("textures")
	static void versionTest$setTextures(final LegacyTextures textures) {
		throw new AssertionError();
	}
}
