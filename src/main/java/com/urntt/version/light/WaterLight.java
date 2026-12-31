package com.urntt.version.light;

import com.mojang.serialization.Codec;
import com.urntt.version.VersionMod;
import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * {@link Features#WATER_LIGHT}: how much light water and ice take away. Vanilla keeps the number in each block state
 * ({@code BlockStateBase.getLightDampening}), so only the light engine asks here.
 */
public final class WaterLight {
	private static final int OLDER = 3;
	/** Saved with the chunks whose light is that of 1.8.9. */
	private static final AttachmentType<Boolean> HAS_OLDER_LIGHT = AttachmentRegistry.createPersistent(
			Identifier.fromNamespaceAndPath(VersionMod.MOD_ID, "older_water_light"), Codec.BOOL);

	private WaterLight() {
	}

	/** Called before any world loads, so that the game knows what is saved with chunks. */
	public static void register() {
		// The class has done it.
	}

	/** Whether light in {@code level} is worked out as in 1.8.9. After a change of the version, that is so a moment later. */
	public static boolean isOlder(final BlockGetter level) {
		return level instanceof WaterLitLevel world && world.version$hasOlderWater();
	}

	/** Whether the version that is chosen now is 1.8.9. */
	public static boolean shouldBeOlder(final Level level) {
		return VersionRules.is(Features.WATER_LIGHT, GameVersion.V1_8_9, level.isClientSide());
	}

	/** Whether the versions differ about {@code state}: water, also where it is in other blocks, and ice that melts. */
	public static boolean isDim(final BlockState state) {
		return state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE) || state.getFluidState().is(FluidTags.WATER);
	}

	/** How much light {@code state} took away in 1.8.9, while it is {@code current} now. */
	public static int older(final BlockState state, final int current) {
		return current > 0 && isDim(state) ? Math.max(current, OLDER) : current;
	}

	/** Whether the light of {@code chunk} was worked out as in 1.8.9. */
	public static boolean hasOlderLight(final ChunkAccess chunk) {
		return chunk.getAttachedOrElse(HAS_OLDER_LIGHT, false);
	}

	public static void setOlderLight(final ChunkAccess chunk, final boolean isOlder) {
		if (isOlder != hasOlderLight(chunk)) {
			chunk.setAttached(HAS_OLDER_LIGHT, isOlder ? true : null);
		}
	}
}
