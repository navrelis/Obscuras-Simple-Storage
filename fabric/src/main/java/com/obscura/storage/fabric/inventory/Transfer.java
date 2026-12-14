package com.obscura.storage.fabric.inventory;

import com.google.common.collect.Iterables;

import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;

/** The non-empty views of a storage; Fabric API for 1.19.2 only iterates all of them. */
public final class Transfer {
	private Transfer() {}

	public static <T> Iterable<StorageView<T>> nonEmptyViews(Storage<T> storage) {
		return Iterables.filter(storage, v -> !v.isResourceBlank() && v.getAmount() > 0);
	}
}
