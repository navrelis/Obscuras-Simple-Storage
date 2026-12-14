package com.obscura.storage.gametest;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.neoforge.transfer.IItemHandler;

/** A plain inventory of another mod. NeoForge removed its class of this name in 26.3; this one behaves like it. */
public class ItemStackHandler implements IItemHandler {
	private NonNullList<ItemStack> stacks;

	public ItemStackHandler(int size) {
		stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	/** Empties it. */
	public void setSize(int size) {
		stacks = NonNullList.withSize(size, ItemStack.EMPTY);
	}

	public void setStackInSlot(int slot, ItemStack stack) {
		stacks.set(slot, stack);
	}

	@Override
	public int getSlots() {
		return stacks.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return stacks.get(slot);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty())return ItemStack.EMPTY;
		if (!isItemValid(slot, stack))return stack;
		ItemStack in = stacks.get(slot);
		if (!in.isEmpty() && !ItemStack.isSameItemSameComponents(stack, in))return stack;
		int room = Math.min(getSlotLimit(slot), stack.getMaxStackSize()) - in.getCount();
		if (room <= 0)return stack;
		int moved = Math.min(room, stack.getCount());
		if (!simulate)stacks.set(slot, stack.copyWithCount(in.getCount() + moved));
		return moved == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - moved);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		ItemStack in = stacks.get(slot);
		if (amount <= 0 || in.isEmpty())return ItemStack.EMPTY;
		int moved = Math.min(amount, Math.min(in.getCount(), in.getMaxStackSize()));
		ItemStack out = in.copyWithCount(moved);
		if (!simulate)stacks.set(slot, moved == in.getCount() ? ItemStack.EMPTY : in.copyWithCount(in.getCount() - moved));
		return out;
	}

	@Override
	public int getSlotLimit(int slot) {
		return 99;
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return true;
	}

	/** {@code ItemHandlerHelper.insertItem}: into the slots in order; returns what did not fit. */
	public static ItemStack insert(IItemHandler to, ItemStack stack, boolean simulate) {
		for (int i = 0; i < to.getSlots() && !stack.isEmpty(); i++)stack = to.insertItem(i, stack, simulate);
		return stack;
	}
}
