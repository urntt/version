package com.urntt.version.client.compat.viafabricplus;

import static java.util.Map.entry;

import com.urntt.version.client.compat.ViaFabricPlusBridge;
import com.urntt.version.feature.Feature;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import java.util.Map;
import java.util.Optional;

/**
 * Reads ViaFabricPlus's target version, and knows which features ViaFabricPlus 5.2.1 already emulates for it. Each
 * entry is the newest target ViaFabricPlus emulates the feature's old behavior for, as its version checks in
 * {@code injection.mixin.features} show; {@code docs/behavior.md} lists the mixins. It leaves out features of which
 * ViaFabricPlus only does a part, in the same way as the mod: {@code CARPET_SHAPE} (carpets, not cakes),
 * {@code CROP_OUTLINE} (not nether wart and stems), and {@code SMALL_OUTLINE} (only rails).
 */
final class ViaFabricPlusTarget implements ViaFabricPlusBridge.Target {
	/** The newest targets that still expect 1.7.10's and 1.8.9's behavior: 1.7.6 to 1.7.10, and 1.8.x. */
	private static final ProtocolVersion NEWEST_1_7 = ProtocolVersion.v1_7_6;
	private static final ProtocolVersion NEWEST_1_8 = ProtocolVersion.v1_8;

	private static final Map<Feature, ProtocolVersion> EMULATED = Map.ofEntries(
			entry(Features.VELOCITY_CUTOFF, ProtocolVersion.v1_8),
			entry(Features.COLLISION_ORDER, ProtocolVersion.v1_13_2),
			entry(Features.STEP_UP, ProtocolVersion.v1_20_5),
			entry(Features.SNEAK_EDGE, ProtocolVersion.v1_10),
			entry(Features.MOVEMENT_BLOCK, ProtocolVersion.v1_14_4),
			entry(Features.LADDER_JUMP, ProtocolVersion.v1_13_2),
			entry(Features.POSITION_PACKETS, ProtocolVersion.v1_8),
			entry(Features.SPRINT_WALLS, ProtocolVersion.v1_17_1),
			entry(Features.SPRINT_SLOW_INPUT, ProtocolVersion.v1_14_1),
			entry(Features.SPRINT_BLIND_WATER, ProtocolVersion.v1_21_4),
			entry(Features.SPRINT_START, ProtocolVersion.v1_21_4),
			entry(Features.SNEAK_SLOWDOWN, ProtocolVersion.v1_14_4),
			entry(Features.SNEAK_EYE, ProtocolVersion.v1_8),
			entry(Features.SNEAK_BOX, ProtocolVersion.v1_8),
			entry(Features.POSES, ProtocolVersion.v1_13_2),
			entry(Features.TARGET_MARGIN, ProtocolVersion.v1_8),
			entry(Features.ATTACK_COOLDOWN, ProtocolVersion.v1_8),
			entry(Features.HAND_DIP, ProtocolVersion.v1_8),
			// ViaVersion gives swords a blocking component for these servers, which ViaFabricPlus enables down to b1.8.
			entry(Features.SWORD_BLOCK, ProtocolVersion.v1_8),
			entry(Features.WATER_SINKING, ProtocolVersion.v1_12_2),
			entry(Features.WATER_DESCEND, ProtocolVersion.v1_12_2),
			entry(Features.WATER_SPRINT_DRAG, ProtocolVersion.v1_12_2),
			entry(Features.WATER_CURRENT, ProtocolVersion.v1_12_2),
			entry(Features.WATER_LADDER, ProtocolVersion.v1_13_2),
			entry(Features.TRAPDOOR_LADDER, ProtocolVersion.v1_8),
			entry(Features.BOATS, ProtocolVersion.v1_8),
			entry(Features.FLUID_BOX, ProtocolVersion.v1_12_2),
			entry(Features.FLUID_JUMP, ProtocolVersion.v1_12_2),
			entry(Features.LAVA_MOVEMENT, ProtocolVersion.v1_15_2),
			entry(Features.LAVA_CURRENT, ProtocolVersion.v1_15_2),
			entry(Features.SOUL_SAND, ProtocolVersion.v1_14_4),
			entry(Features.BLOCK_PATH, ProtocolVersion.v1_21_4),
			entry(Features.ENTITY_PUSH, ProtocolVersion.v1_8),
			entry(Features.SLIME_BOUNCE, ProtocolVersion.v26_1),
			entry(Features.CHEST_PAIRS, ProtocolVersion.v1_12_2),
			entry(Features.WATERLOGGING, ProtocolVersion.v1_12_2),
			entry(Features.BED_BOUNCE, ProtocolVersion.v1_11_1),
			entry(Features.PEARL_COOLDOWN, ProtocolVersion.v1_8),
			entry(Features.CHAT_LENGTH, ProtocolVersion.v1_10),
			entry(Features.FALL_DAMAGE, ProtocolVersion.v1_21_4),
			entry(Features.LADDER_SHAPE, ProtocolVersion.v1_8),
			entry(Features.LILY_PAD_SHAPE, ProtocolVersion.v1_8),
			entry(Features.FARMLAND_SHAPE, ProtocolVersion.v1_9_3),
			entry(Features.PANE_SHAPE, ProtocolVersion.v1_8),
			entry(Features.END_PORTAL_FRAME_SHAPE, ProtocolVersion.v1_12_2),
			entry(Features.BREWING_STAND_SHAPE, ProtocolVersion.v1_12_2),
			entry(Features.CAULDRON_SHAPE, ProtocolVersion.v1_12_2),
			entry(Features.HOPPER_SHAPE, ProtocolVersion.v1_12_2),
			entry(Features.ANVIL_SHAPE, ProtocolVersion.v1_12_2),
			entry(Features.FENCE_OUTLINE, ProtocolVersion.v1_8),
			entry(Features.WIRE_OUTLINE, ProtocolVersion.v1_8),
			entry(Features.OWN_SNEAK_OFFSET, ProtocolVersion.v1_11_1),
			entry(Features.USE_SWING, ProtocolVersion.v1_14_4),
			entry(Features.DROP_SWING, ProtocolVersion.v1_14_4),
			entry(Features.RECIPE_BOOK, ProtocolVersion.v1_11_1),
			entry(Features.PICK_INVENTORY, ProtocolVersion.v1_8),
			entry(Features.ARMOR_SWAP, ProtocolVersion.v1_19_3),
			entry(Features.ENTITY_LERP, ProtocolVersion.v26_2),
			// For servers older than 1.8, ViaFabricPlus emulates those versions' own rules here.
			entry(Features.MINING_FATIGUE, ProtocolVersion.v1_7_6),
			entry(Features.MINING_WHILE_USING, ProtocolVersion.v1_7_6),
			entry(Features.MISS_DELAY, ProtocolVersion.v1_7_6),
			entry(Features.MOB_MOTION, ProtocolVersion.v1_7_6));

	@Override
	public Optional<GameVersion> legacyVersion() {
		ProtocolVersion target = ViaFabricPlus.api().targetVersion();
		if (target.olderThanOrEqualTo(NEWEST_1_7)) {
			return Optional.of(GameVersion.V1_7_10);
		}
		return target.olderThanOrEqualTo(NEWEST_1_8) ? Optional.of(GameVersion.V1_8_9) : Optional.empty();
	}

	@Override
	public boolean emulates(final Feature feature) {
		if (feature == Features.SNEAK_CAMERA) {
			// The camera drops at once only while ViaFabricPlus's "sneak instantly" setting applies to the target.
			return ViaFabricPlus.api().settings().visual().sneakInstantly().isActive();
		}
		ProtocolVersion newest = EMULATED.get(feature);
		return newest != null && ViaFabricPlus.api().targetVersion().olderThanOrEqualTo(newest);
	}
}
