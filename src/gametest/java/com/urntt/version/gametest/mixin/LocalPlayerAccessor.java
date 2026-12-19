package com.urntt.version.gametest.mixin;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: restarts the countdown after which the client sends its position even without moving. */
@Mixin(LocalPlayer.class)
public interface LocalPlayerAccessor {
	@Accessor("positionReminder")
	void versionTest$setPositionReminder(int ticks);
}
