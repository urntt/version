package com.urntt.version.client.mixin.animation;

import net.minecraft.client.model.player.PlayerModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a player model has slim arms, for {@code LegacyHeldItems}. */
@Mixin(PlayerModel.class)
public interface PlayerModelAccessor {
	@Accessor("slim")
	boolean version$isSlim();
}
