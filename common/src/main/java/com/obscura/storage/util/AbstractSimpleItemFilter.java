package com.obscura.storage.util;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.components.SimpleItemFilterComponent;
import com.obscura.storage.components.StackData;

/** The stored settings of an Item Filter, edited by its menu. */
public class AbstractSimpleItemFilter {
	protected SimpleContainer filter;
	protected ItemStack stack;
	protected boolean matchNBT, allowList;

	public AbstractSimpleItemFilter(ItemStack stack) {
		this.stack = stack;
		filter = new SimpleContainer(9);
		SimpleItemFilterComponent c = StackData.get(stack, StackData.SIMPLE_FILTER);
		if (c != null) {
			c.stacks().forEach(filter::addItem);
			matchNBT = c.matchComp();
			allowList = c.allowList();
		}
	}

	public void flush() {
		List<ItemStack> stacks = new ArrayList<>(filter.getContainerSize());
		for (int i = 0; i < filter.getContainerSize(); i++)stacks.add(filter.getItem(i));
		StackData.set(stack, StackData.SIMPLE_FILTER, new SimpleItemFilterComponent(stacks, matchNBT, allowList));
	}

	public SimpleContainer getContainer() {
		return filter;
	}

	public boolean isMatchNBT() {
		return matchNBT;
	}

	public void setMatchNBT(boolean matchNBT) {
		this.matchNBT = matchNBT;
	}

	public boolean isAllowList() {
		return allowList;
	}

	public void setAllowList(boolean allowList) {
		this.allowList = allowList;
	}
}
