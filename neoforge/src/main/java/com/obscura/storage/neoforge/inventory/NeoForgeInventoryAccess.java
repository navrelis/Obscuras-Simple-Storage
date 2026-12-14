package com.obscura.storage.neoforge.inventory;

import com.obscura.storage.neoforge.transfer.IItemHandler;

import com.obscura.storage.inventory.PlatformInventoryAccess;

/** An access with this loader's handler type; counts slots on the handler. */
public interface NeoForgeInventoryAccess extends PlatformInventoryAccess {
	@Deprecated
	@Override
	IItemHandler get();

	@Override
	default int getFreeSlotCount() {
		IItemHandler itemHandler = get();
		if (itemHandler == null)return 0;
		int empty = 0;
		for(int i = 0;i<itemHandler.getSlots();i++) {
			if(itemHandler.getStackInSlot(i).isEmpty())empty++;
		}
		return empty;
	}

	@Override
	default int getSlotCount() {
		IItemHandler itemHandler = get();
		if (itemHandler == null)return 0;
		return itemHandler.getSlots();
	}
}
