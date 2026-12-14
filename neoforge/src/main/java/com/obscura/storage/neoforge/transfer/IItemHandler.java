package com.obscura.storage.neoforge.transfer;

import net.minecraft.world.item.ItemStack;

/**
 * The slot view the mod's inventory code works with. NeoForge removed its interface of this name in
 * 26.3; capabilities cross over in {@link TransferItemHandler} and {@link LegacyItemHandler}.
 */
public interface IItemHandler {
	int getSlots();

	/** Must not be modified by the caller. */
	ItemStack getStackInSlot(int slot);

	/** Returns what did not fit. */
	ItemStack insertItem(int slot, ItemStack stack, boolean simulate);

	ItemStack extractItem(int slot, int amount, boolean simulate);

	int getSlotLimit(int slot);

	boolean isItemValid(int slot, ItemStack stack);
}
