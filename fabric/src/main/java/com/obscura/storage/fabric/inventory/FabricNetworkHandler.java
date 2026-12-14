package com.obscura.storage.fabric.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.oldstorage.MergedStorage;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Spliterator;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;

import com.google.common.collect.MapMaker;

import com.obscura.storage.inventory.IInventoryAccess.IInventory;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IProxy;

public class FabricNetworkHandler implements Storage<ItemVariant>, IProxy, com.obscura.storage.oldstorage.IProxy {
	private static final Map<IInventory, FabricNetworkHandler> WRAPPERS = new MapMaker().weakValues().makeMap();
	private IInventory access;

	private Storage<ItemVariant> getP() {
		return access.getInventoryAccess().getPlatformHandler();
	}

	public static FabricNetworkHandler of(IInventory access) {
		return WRAPPERS.computeIfAbsent(access, FabricNetworkHandler::new);
	}

	private FabricNetworkHandler(IInventory access) {
		this.access = access;
	}

	@Override
	public void forEach(Consumer<? super StorageView<ItemVariant>> action) {
		getP().forEach(action);
	}

	@Override
	public Spliterator<StorageView<ItemVariant>> spliterator() {
		return getP().spliterator();
	}

	@Override
	public boolean supportsInsertion() {
		return getP().supportsInsertion();
	}

	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return getP().insert(resource, maxAmount, transaction);
	}

	@Override
	public boolean supportsExtraction() {
		return getP().supportsExtraction();
	}

	@Override
	public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return getP().extract(resource, maxAmount, transaction);
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		return getP().iterator();
	}

	@Override
	public Iterator<StorageView<ItemVariant>> nonEmptyIterator() {
		return getP().nonEmptyIterator();
	}

	@Override
	public Iterable<StorageView<ItemVariant>> nonEmptyViews() {
		return getP().nonEmptyViews();
	}

	@Override
	public long getVersion() {
		return getP().getVersion();
	}

	/** What the old engine finds behind this handler: the view of the network, or the plain inventory it stands for. */
	@Override
	public Storage<ItemVariant> get() {
		IInventoryAccess root = access.getInventoryAccess().getRootHandler(Collections.newSetFromMap(new IdentityHashMap<>()));
		if (root instanceof MultiInventoryAccess net)return MergedStorage.of(net);
		Storage<ItemVariant> handler = root.getPlatformHandler();
		// Proxies facing each other: following them would never end
		return handler instanceof com.obscura.storage.oldstorage.IProxy ? Storage.empty() : handler;
	}

	@Override
	public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
		return access.getInventoryAccess().getRootHandler(dejaVu);
	}
}
