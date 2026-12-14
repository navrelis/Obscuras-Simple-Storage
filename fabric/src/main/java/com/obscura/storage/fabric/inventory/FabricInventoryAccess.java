package com.obscura.storage.fabric.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess;

/** An access with this loader's handler type; counts slots on the handler. */
public interface FabricInventoryAccess extends PlatformInventoryAccess {
	/**
	 * What {@code access} reads from in the end, behind filters, labels and proxies: equal as long as it is the same
	 * block entity (and the same other half of a double chest). Never compares storages or their views, both can be new
	 * objects on every lookup. Null for a network, or when there is nothing.
	 */
	static Object sourceOf(IInventoryAccess access) {
		return access.getRootHandler(Collections.newSetFromMap(new IdentityHashMap<>())) instanceof FabricBlockInventoryAccess b ? b.source() : null;
	}

	@Deprecated
	@Override
	Storage<ItemVariant> get();

	@Override
	default int getFreeSlotCount() {
		Storage<ItemVariant> h = get();
		if (h == null)return 0;
		int em = 0;
		for (StorageView<ItemVariant> slot : h) {
			if (slot.isResourceBlank())em++;
		}
		return em;
	}

	@Override
	default int getSlotCount() {
		Storage<ItemVariant> h = get();
		if (h == null)return 0;
		int cnt = 0;
		for (StorageView<ItemVariant> slot : h)cnt++;
		return cnt;
	}
}
