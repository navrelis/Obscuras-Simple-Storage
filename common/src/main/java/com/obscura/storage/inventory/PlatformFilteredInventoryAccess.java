package com.obscura.storage.inventory;

import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.util.Priority.IPriority;

/** An inventory behind a filter, made by {@code IStorageHelper.filtered}. */
public interface PlatformFilteredInventoryAccess extends IInventoryAccess, IPriority {
	IFilter getFilter();

	IInventoryAccess getActualInventory();
}
