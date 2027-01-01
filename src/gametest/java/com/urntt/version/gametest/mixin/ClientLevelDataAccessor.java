package com.urntt.version.gametest.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: makes a flat world look like another one, without generating that. */
@Mixin(ClientLevel.ClientLevelData.class)
public interface ClientLevelDataAccessor {
	@Mutable
	@Final
	@Accessor("isFlat")
	void versionTest$setFlat(boolean isFlat);
}
