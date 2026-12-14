package com.obscura.storage.inventory.filter;

import java.util.List;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.item.IItemFilter;
import com.obscura.storage.util.BlockFaceReference;

public class ItemFilterHandler implements ItemPredicate {
	private List<ItemStack> filter;
	private ItemFilter[] predicates;
	private BlockFaceReference face;

	public ItemFilterHandler(List<ItemStack> filter, BlockFaceReference face) {
		this.filter = filter;
		this.face = face;
		this.predicates = new ItemFilter[0];
	}

	@Override
	public boolean test(StoredItemStack resource) {
		if(predicates.length != filter.size()) {
			predicates = new ItemFilter[filter.size()];
		}
		for (int i = 0; i < filter.size(); i++) {
			ItemStack is = filter.get(i);
			if(is.isEmpty())continue;
			if(is.getItem() instanceof IItemFilter f) {
				if (predicates[i] == null || !predicates[i].configMatch(is)) {
					predicates[i] = f.createFilter(face, is);
				}
				if(predicates[i].test(resource))return true;
				else continue;
			} else if(predicates[i] != null) {
				predicates[i] = null;
			}
			if(ItemStack.isSameItemSameTags(resource.getStack(), is))return true;
		}
		return false;
	}
}
