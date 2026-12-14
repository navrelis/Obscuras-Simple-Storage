package com.obscura.storage.inventory.filter;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.AbstractTagFilter;

public class TagFilter extends AbstractTagFilter implements ItemFilter {

	public TagFilter(ItemStack stack) {
		super(stack);
	}

	@Override
	public boolean configMatch(ItemStack stack) {
		return stack == this.stack;
	}

	@Override
	public boolean test(StoredItemStack stack) {
		return test(stack.getStack());
	}

	/** Tag membership is looked up live, so /reload needs no notification. */
	@Override
	public boolean test(ItemStack stack) {
		return test0(stack) == allowList;
	}

	private boolean test0(ItemStack stack) {
		for (int i = 0; i < tags.size(); i++) {
			if(stack.is(tags.get(i)))return true;
		}
		return false;
	}
}
