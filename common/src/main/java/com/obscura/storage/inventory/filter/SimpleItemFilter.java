package com.obscura.storage.inventory.filter;

import java.util.Objects;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.AbstractSimpleItemFilter;

public class SimpleItemFilter extends AbstractSimpleItemFilter implements ItemFilter {

	public SimpleItemFilter(ItemStack stack) {
		super(stack);
	}

	@Override
	public boolean test(StoredItemStack stack) {
		return test(stack.getStack());
	}

	@Override
	public boolean test(ItemStack stack) {
		return test0(stack) == allowList;
	}

	private boolean test0(ItemStack stack) {
		for(int i = 0;i<filter.getContainerSize();i++) {
			ItemStack f = filter.getItem(i);
			if(f.isEmpty())continue;
			if(stack.is(f.getItem()) && (!matchNBT || nbtEquals(stack.getTag(), f.getTag())))return true;
		}
		return false;
	}

	private static boolean nbtEquals(CompoundTag a, CompoundTag b) {
		if (a != null && a.isEmpty())a = null;
		if (b != null && b.isEmpty())b = null;
		return Objects.equals(a, b);
	}

	@Override
	public boolean configMatch(ItemStack stack) {
		return stack == this.stack;
	}
}
