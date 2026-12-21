package com.urntt.version.client.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.urntt.version.client.sound.LegacySounds;
import com.urntt.version.feature.Features;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@link Features#ATTACK_SOUNDS} and {@link Features#ARMOR_SOUNDS}: the sounds 1.8.9 did not have are not played. Every
 * sound the client plays, at once or delayed, passes through {@code SoundEngine.play}, whoever asked for it.
 */
@Mixin(SoundEngine.class)
public abstract class SoundEngineMixin {
	@WrapMethod(method = "play")
	private SoundEngine.PlayResult version$withoutLaterSounds(final SoundInstance instance,
			final Operation<SoundEngine.PlayResult> original) {
		if (LegacySounds.silenced(instance.getIdentifier())) {
			return SoundEngine.PlayResult.NOT_STARTED;
		}
		return original.call(instance);
	}
}
