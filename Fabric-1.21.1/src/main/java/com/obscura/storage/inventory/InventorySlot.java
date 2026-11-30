package com.obscura.storage.inventory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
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

public class InventorySlot implements Storage<ItemVariant> {
	/** Server thread only, see {@link #orphan}. */
	private static final List<ItemStack> ORPHANS = new ArrayList<>();
	private StorageView<ItemVariant> view;
	private Storage<ItemVariant> parent;
	private IChangeNotifier ch;
	private Set<StorageView<ItemVariant>> seen;
	/** What this slot belonged to when it was found, see {@link IChangeNotifier#isUsable}. */
	private final Object source;

	public InventorySlot(Storage<ItemVariant> parent, StorageView<ItemVariant> h, IChangeNotifier notif, Set<StorageView<ItemVariant>> seen) {
		this(parent, h, notif, seen, null);
	}

	public InventorySlot(Storage<ItemVariant> parent, StorageView<ItemVariant> h, IChangeNotifier notif, Set<StorageView<ItemVariant>> seen, Object source) {
		this.source = source;
		this.parent = parent;
		this.ch = notif;
		this.view = h;
		this.seen = seen;
	}

	public ItemStack getStack() {
		return view == null ? ItemStack.EMPTY : view.getResource().toStack((int) view.getAmount());
	}

	/** Checked before a transaction is opened. */
	private boolean isUsable() {
		return ch.isUsable(this);
	}

	public ItemStack insert(ItemStack stack) {
		if (!isUsable())return stack;
		try (Transaction tr = Transaction.openOuter()) {
			long ins = insert(ItemVariant.of(stack), stack.getCount(), tr);
			if (ins == 0)return stack;
			tr.commit();
			notifyChange();
			if (ins < stack.getCount()) {
				return stack.copyWithCount((int) (stack.getCount() - ins));
			} else {
				return ItemStack.EMPTY;
			}
		}
	}

	/**
	 * Items that came out of an inventory but are not what was asked for and could not be put back. Whoever started
	 * the extraction and has a place in the world collects them with {@link #takeOrphans} in the same
	 * call (in a finally block) and drops them, so they never vanish. A slot here always extracts the resource it holds, so on Fabric only the
	 * shared merge checks can hand on an orphan.
	 */
	public static void orphan(ItemStack stack) {
		if (stack.isEmpty())return;
		com.obscura.storage.StorageMod.LOGGER.warn("Item extraction gave {} instead of the item asked for, handing it on", stack);
		ORPHANS.add(stack);
	}

	/** The {@link #orphan}s since the last call, and forgets them. */
	public static List<ItemStack> takeOrphans() {
		if (ORPHANS.isEmpty())return List.of();
		List<ItemStack> l = new ArrayList<>(ORPHANS);
		ORPHANS.clear();
		return l;
	}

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

	public boolean transferTo(int i, InventorySlot to) {
		if (!isUsable() || !to.isUsable())return false;
		try (Transaction tr = Transaction.openOuter()) {
			long t = StorageUtil.move(this, to, Predicates.alwaysTrue(), i, tr);
			if (t > 0) {
				tr.commit();
				notifyChange();
				to.notifyChange();
				return true;
			}
		}
		return false;
	}

	/**
	 * {@link #transferTo} for callers that need the exact amount: moves up to {@code i} items into
	 * {@code to} in one transaction and returns how many arrived there (0 when nothing moved).
	 * {@code orphans} is never called here: a transaction moves the items or leaves them where they
	 * were. The NeoForge twin needs it.
	 */
	public int transferCount(int i, InventorySlot to, Consumer<ItemStack> orphans) {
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

	public StorageView<ItemVariant> getView() {
		return view;
	}

	@SuppressWarnings("unchecked")
	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		if (view instanceof Storage slot) {
			return slot.insert(resource, maxAmount, transaction);
		} else {
			return StorageUtil.tryInsertStacking(parent, resource, maxAmount, transaction);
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

	private void notifyChange() {
		ch.onSlotChanged(this);
	}

	/** The tracker that handed this slot out. */
	public IChangeNotifier getNotifier() {
		return ch;
	}

	Object getSource() {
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
