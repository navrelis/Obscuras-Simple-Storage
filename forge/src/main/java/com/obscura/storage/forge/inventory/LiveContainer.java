package com.obscura.storage.forge.inventory;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;

/**
 * A block without a block entity that offers a container (the composter): vanilla makes a new, single-use container
 * on every call. One handler that stays the same, as the change tracker takes a new handler for a change.
 */
record LiveContainer(Level level, BlockPos pos, Direction side) implements IItemHandler {
	private IItemHandler now() {
		IItemHandler h = ForgeBlockInventoryAccess.containerAt(level, pos, side);
		return h != null ? h : EmptyHandler.INSTANCE;
	}

	@Override
	public int getSlots() {
		return now().getSlots();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		IItemHandler h = now();
		return slot < h.getSlots() ? h.getStackInSlot(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		IItemHandler h = now();
		return slot < h.getSlots() ? h.insertItem(slot, stack, simulate) : stack;
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		IItemHandler h = now();
		return slot < h.getSlots() ? h.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
	}

	@Override
	public int getSlotLimit(int slot) {
		IItemHandler h = now();
		return slot < h.getSlots() ? h.getSlotLimit(slot) : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		IItemHandler h = now();
		return slot < h.getSlots() && h.isItemValid(slot, stack);
	}
}
