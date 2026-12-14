package com.obscura.storage.util;

import com.obscura.storage.components.StackData;
import java.util.ArrayList;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.components.SimpleItemFilterComponent;

public class AbstractSimpleItemFilter {
	protected SimpleContainer filter;
	protected ItemStack stack;
	protected boolean matchNBT, allowList;

	public AbstractSimpleItemFilter(ItemStack stack) {
		this.stack = stack;
		SimpleItemFilterComponent c = StackData.get(stack, StackData.SIMPLE_FILTER);
		if (c != null) {
			filter = new SimpleContainer(c.stacks().toArray(ItemStack[]::new)) {
				@Override
				public void setChanged() {
					filterChanged();
				}
			};
			matchNBT = c.matchComp();
			allowList = c.allowList();
		} else
			filter = new SimpleContainer(9) {
				@Override
				public void setChanged() {
					filterChanged();
				}
			};
	}

	public void flush() {
		SimpleItemFilterComponent c = new SimpleItemFilterComponent(new ArrayList<>(filter.getItems()), matchNBT, allowList);
		StackData.apply(stack, StackData.SIMPLE_FILTER, c);
	}

	/** Called after a setting that changes how the filter matches was changed. */
	protected void onConfigChanged() {
	}

	public SimpleContainer getContainer() {
		return filter;
	}

	public boolean isMatchNBT() {
		return matchNBT;
	}

	public void setMatchNBT(boolean matchNBT) {
		this.matchNBT = matchNBT;
		onConfigChanged();
	}

	public boolean isAllowList() {
		return allowList;
	}

	public void setAllowList(boolean allowList) {
		this.allowList = allowList;
		onConfigChanged();
	}

	/** The filter container's listener. */
	protected void filterChanged() {
	}
}
