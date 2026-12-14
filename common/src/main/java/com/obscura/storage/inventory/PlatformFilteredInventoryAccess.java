package com.obscura.storage.inventory;

import com.obscura.storage.util.Priority.IPriority;
import com.obscura.storage.inventory.filter.IFilter;

/** An inventory behind a filter, made by {@code IStorageHelper.filtered}. */
public interface PlatformFilteredInventoryAccess extends IInventoryAccess, IPriority {
	IFilter getFilter();

	IInventoryAccess getActualInventory();
}
