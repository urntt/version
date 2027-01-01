package com.urntt.version.client.hud;

import com.urntt.version.VersionRules;
import com.urntt.version.feature.Features;
import com.urntt.version.feature.GameVersion;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * What 1.8.9 did not change places in the inventory for: a block that is picked ({@link Features#PICK_INVENTORY}) and armor that
 * is used ({@link Features#ARMOR_SWAP}). The server would do both, so the client does not ask it to.
 */
public final class LegacySwaps {
	private LegacySwaps() {
	}

	/**
	 * Picks like 1.8.9's {@code MinecraftClient.doPick} and {@code PlayerInventory.method_7969} without creative mode: only
	 * blocks, and only if they are in the hotbar, no matter what they are called.
	 *
	 * @return whether that is all that happens
	 */
	public static boolean pick(final Minecraft minecraft) {
		if (!VersionRules.clientIs(Features.PICK_INVENTORY, GameVersion.V1_8_9) || minecraft.player.hasInfiniteMaterials()) {
			return false;
		}
		if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = hit.getBlockPos();
			ItemStack picked = minecraft.level.getBlockState(pos).getCloneItemStack(minecraft.level, pos, false);
			Inventory inventory = minecraft.player.getInventory();
			for (int slot = 0; slot < Inventory.getSelectionSize() && !picked.isEmpty(); slot++) {
				if (ItemStack.isSameItem(inventory.getItem(slot), picked)) {
					inventory.setSelectedSlot(slot);
					break;
				}
			}
		}
		return true;
	}

	/** Whether {@code item} is armor that 1.8.9 would not have put on ({@code ArmorItem.method_3371}), as {@code player} wears some. */
	public static boolean isKept(final Player player, final ItemStack item) {
		Equippable equippable = item.get(DataComponents.EQUIPPABLE);
		return VersionRules.clientIs(Features.ARMOR_SWAP, GameVersion.V1_8_9) && equippable != null && equippable.swappable()
				&& equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !player.getItemBySlot(equippable.slot()).isEmpty();
	}
}
