package com.urntt.version.gametest.mixin;

import net.minecraft.client.entity.ClientAvatarState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Test only: where a player's cape is, and how the player has walked. */
@Mixin(ClientAvatarState.class)
public interface ClientAvatarStateAccessor {
	@Accessor("xCloak")
	void versionTest$setCapeX(double x);

	@Accessor("yCloak")
	void versionTest$setCapeY(double y);

	@Accessor("zCloak")
	void versionTest$setCapeZ(double z);

	@Accessor("bob")
	void versionTest$setBob(float bob);

	@Accessor("walkDist")
	void versionTest$setWalked(float walked);
}
