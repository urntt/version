package com.urntt.version.client.mixin.movement;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Whether a player would fit where they are in another pose. */
@Mixin(Player.class)
public interface PlayerFitInvoker {
	@Invoker("canPlayerFitWithinBlocksAndEntitiesWhen")
	boolean version$fits(Pose pose);
}
