package com.obscura.storage.fabric.inventory;

import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import com.obscura.storage.util.Compat;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.function.Consumer;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageUtil;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.impl.transfer.TransferApiImpl;
import net.minecraft.world.item.ItemStack;

import com.google.common.base.Predicates;

import com.obscura.storage.inventory.IInventoryAccess.IChangeNotifier;
import com.obscura.storage.inventory.InventorySlot;

public class FabricInventorySlot extends InventorySlot implements Storage<ItemVariant> {
	private StorageView<ItemVariant> view;
	private Storage<ItemVariant> parent;
	private Set<StorageView<ItemVariant>> seen;
	/** What this slot belonged to when it was found, see {@link IChangeNotifier#isUsable}. */
	private final Object source;

	public FabricInventorySlot(Storage<ItemVariant> parent, StorageView<ItemVariant> h, IChangeNotifier notif, Set<StorageView<ItemVariant>> seen) {
		this(parent, h, notif, seen, null);
	}

	public FabricInventorySlot(Storage<ItemVariant> parent, StorageView<ItemVariant> h, IChangeNotifier notif, Set<StorageView<ItemVariant>> seen, Object source) {
		super(notif);
		this.source = source;
		this.parent = parent;
		this.view = h;
		this.seen = seen;
	}

	@Override
	public ItemStack getStack() {
		return view == null ? ItemStack.EMPTY : view.getResource().toStack((int) view.getAmount());
	}

	@Override
	public ItemStack insert(ItemStack stack) {
		if (!isUsable())return stack;
		try (Transaction tr = Transaction.openOuter()) {
			long ins = insert(ItemVariant.of(stack), stack.getCount(), tr);
			if (ins == 0)return stack;
			tr.commit();
			notifyChange();
			if (ins < stack.getCount()) {
				return Compat.copyWithCount(stack, (int) (stack.getCount() - ins));
			} else {
				return ItemStack.EMPTY;
			}
		}
	}

	@Override
	public ItemStack extract(int i) {
		if (view == null || !isUsable())return ItemStack.EMPTY;
		try (Transaction tr = Transaction.openOuter()) {
			var r = view.getResource();
			long ex = view.extract(r, i, tr);
			if (ex > 0) {
				tr.commit();
				notifyChange();
				return r.toStack((int) ex);
			}
		}
		return ItemStack.EMPTY;
	}

	/**
	 * Moves in one transaction. {@code orphans} is never called here: a transaction moves the items or
	 * leaves them where they were.
	 */
	@Override
	public int transferCount(int i, InventorySlot dest, Consumer<ItemStack> orphans) {
		FabricInventorySlot to = (FabricInventorySlot) dest;
		if (i <= 0 || !isUsable() || !to.isUsable())return 0;
		try (Transaction tr = Transaction.openOuter()) {
			long t = StorageUtil.move(this, to, Predicates.alwaysTrue(), i, tr);
			if (t > 0) {
				tr.commit();
				notifyChange();
				to.notifyChange();
				return (int) t;
			}
		}
		return 0;
	}

	@Override
	public StorageView<ItemVariant> getView() {
		return view;
	}

	@SuppressWarnings("unchecked")
	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		if (view instanceof Storage slot) {
			return slot.insert(resource, maxAmount, transaction);
		} else {
			return parent instanceof InventoryStorage inv ? StorageUtil.insertStacking(inv.getSlots(), resource, maxAmount, transaction) : parent.insert(resource, maxAmount, transaction);
		}
	}

	@Override
	public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		return view == null ? 0 : view.extract(resource, maxAmount, transaction);
	}

	@Override
	public Iterator<StorageView<ItemVariant>> iterator() {
		if (view == null)return Collections.emptyIterator();
		return TransferApiImpl.singletonIterator(view);
	}

	public Object getSource() {
		return source;
	}

	public Set<StorageView<ItemVariant>> getSeen() {
		return seen;
	}

	public Set<StorageView<ItemVariant>> nextSlot() {
		if (seen == Collections.EMPTY_SET)seen = new HashSet<>();
		seen.add(view.getUnderlyingView());
		return seen;
	}
}
