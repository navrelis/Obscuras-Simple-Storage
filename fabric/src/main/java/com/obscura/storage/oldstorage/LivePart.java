package com.obscura.storage.oldstorage;

import java.util.Iterator;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import com.obscura.storage.inventory.IInventoryAccess;

/**
 * A member of a new engine network as a part of its {@link MergedStorage} view. It asks the access for the
 * inventory on every call: a chest replaced in the same tick must not be read or filled any more.
 */
public class LivePart implements Storage<ItemVariant>, IProxy {
	private final IInventoryAccess access;

	public LivePart(IInventoryAccess access) {
		this.access = access;
	}

	@Override
	public Storage<ItemVariant> get() {
		return access.getPlatformHandler();
	}

	@Override
	public boolean supportsInsertion() {
		return get().supportsInsertion();
	}

	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return get().insert(resource, maxAmount, transaction);
	}

	@Override
	public boolean supportsExtraction() {
		return get().supportsExtraction();
	}

	@Override
	public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return get().extract(resource, maxAmount, transaction);
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		return get().iterator();
	}

	@Override
	public Iterator<StorageView<ItemVariant>> nonEmptyIterator() {
		return get().nonEmptyIterator();
	}

	@Override
	public long getVersion() {
		return get().getVersion();
	}

	@Override
	public String toString() {
		return "LivePart: {" + access + "}";
	}
}
