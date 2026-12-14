package com.obscura.storage.oldstorage;

import net.minecraft.world.item.ItemStack;

import net.minecraftforge.items.IItemHandler;

import com.obscura.storage.inventory.IInventoryAccess;

/**
 * A member of a new engine network as a part of its {@link MergedStorage} view. It asks the access for the
 * inventory on every call: a chest replaced in the same tick must not be read or filled any more.
 */
public class LivePart implements IItemHandler, IProxy, ItemHandlers.Delegating {
	private final IInventoryAccess access;

	public LivePart(IInventoryAccess access) {
		this.access = access;
	}

	@Override
	public IItemHandler get() {
		return access.getPlatformHandler();
	}

	@Override
	public IItemHandler getDelegate() {
		return get();
	}

	@Override
	public int getSlots() {
		return get().getSlots();
	}

	// The inventory can have become smaller since the caller asked for the slot count

	@Override
	public ItemStack getStackInSlot(int slot) {
		IItemHandler h = get();
		return slot < h.getSlots() ? h.getStackInSlot(slot) : ItemStack.EMPTY;
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		IItemHandler h = get();
		return slot < h.getSlots() ? h.insertItem(slot, stack, simulate) : stack;
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		IItemHandler h = get();
		return slot < h.getSlots() ? h.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
	}

	@Override
	public int getSlotLimit(int slot) {
		IItemHandler h = get();
		return slot < h.getSlots() ? h.getSlotLimit(slot) : 0;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		IItemHandler h = get();
		return slot < h.getSlots() && h.isItemValid(slot, stack);
	}

	@Override
	public String toString() {
		return "LivePart: {" + access + "}";
	}
}
