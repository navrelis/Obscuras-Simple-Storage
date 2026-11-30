package com.obscura.storage.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import com.obscura.storage.inventory.IInventoryAccess.IChangeNotifier;

public class InventorySlot {
	/** Server thread only, see {@link #orphan}. */
	private static final List<ItemStack> ORPHANS = new ArrayList<>();
	private final IItemHandler handler;
	private final IChangeNotifier notifier;
	private final int id;
	/**
	 * The item (with its components) this slot was handed out for, null for an empty slot. A tracker finds
	 * slots by what it remembers, and the slot may hold something else by the time it is taken from.
	 */
	private final ItemStack expected;

	public InventorySlot(IItemHandler h, IChangeNotifier notifier, int i) {
		this(h, notifier, i, null);
	}

	public InventorySlot(IItemHandler h, IChangeNotifier notifier, int i, ItemStack expected) {
		this.handler = h;
		this.notifier = notifier;
		this.id = i;
		this.expected = expected;
	}

	public ItemStack getStack() {
		return handler.getStackInSlot(id);
	}

	/** Asked again after every step that can change the world: there are no transactions. */
	private boolean isUsable() {
		return notifier.isUsable(this);
	}

	/** Whether {@code is} is the item this slot was handed out for. */
	private boolean isExpected(ItemStack is) {
		return expected == null || ItemStack.isSameItemSameComponents(is, expected);
	}

	/**
	 * Takes up to {@code amount} of the item this slot was handed out for, never anything else. The handler
	 * (with the filter and the live keep-last limit when filtered) simulates first; when it would give nothing or
	 * another item, the tracker takes the slot's live contents in and nothing is taken. Should the real extraction
	 * still give another item, it goes back into the handler, and whatever the handler refuses becomes an
	 * {@link #orphan}.
	 */
	public ItemStack extract(int amount) {
		if (!isUsable())return ItemStack.EMPTY;
		ItemStack sim = handler.extractItem(id, amount, true);
		if (sim.isEmpty() || !isExpected(sim)) {
			notifyChange();
			return ItemStack.EMPTY;
		}
		ItemStack is = handler.extractItem(id, sim.getCount(), false);
		if (is.isEmpty())return is;
		if (!isExpected(is)) {
			orphan(putBack(is));
			is = ItemStack.EMPTY;
		}
		notifyChange();
		return is;
	}

	/** Puts an item that should not have come out back into its handler and returns what the handler refuses. */
	private ItemStack putBack(ItemStack is) {
		if (!isUsable())return is;
		ItemStack rem = handler.insertItem(id, is, false);
		for (int i = 0; !rem.isEmpty() && i < handler.getSlots(); i++)rem = handler.insertItem(i, rem, false);
		return rem;
	}

	/**
	 * Items that came out of an inventory but are not what was asked for and could not be put back (a handler
	 * that broke its own simulation). Whoever started the extraction and has a place in the world collects them
	 * with {@link #takeOrphans} in the same call (in a finally block) and drops them, so they never vanish.
	 */
	public static void orphan(ItemStack stack) {
		if (stack.isEmpty())return;
		com.obscura.storage.StorageMod.LOGGER.warn("{} came out of an inventory but could not be used or put back, handing it on", stack);
		ORPHANS.add(stack);
	}

	/** The {@link #orphan}s since the last call, and forgets them. */
	public static List<ItemStack> takeOrphans() {
		if (ORPHANS.isEmpty())return List.of();
		List<ItemStack> l = new ArrayList<>(ORPHANS);
		ORPHANS.clear();
		return l;
	}

	public ItemStack insert(ItemStack stack) {
		if (!isUsable())return stack;
		int c = stack.getCount();
		ItemStack is = handler.insertItem(id, stack, false);
		if (c != is.getCount())notifyChange();
		return is;
	}

	/** {@link #transferCount} with whatever neither side takes as an {@link #orphan}: the caller must collect it. */
	public boolean transferTo(int amount, InventorySlot to) {
		return transferCount(amount, to, InventorySlot::orphan) > 0;
	}

	/**
	 * Simulates, then moves up to {@code amount} items into {@code to} and returns how many arrived
	 * there (0 when nothing moved). An item other than the simulated one never reaches {@code to}, it
	 * goes back into this handler. Whatever the destination refuses after all goes back to this slot;
	 * if even that fails (IItemHandler has no transactions) the rest is handed to {@code orphans}, so
	 * the caller can keep it from vanishing.
	 */
	public int transferCount(int amount, InventorySlot to, Consumer<ItemStack> orphans) {
		if (amount <= 0 || !isUsable() || !to.isUsable())return 0;
		ItemStack is = handler.extractItem(id, amount, true);
		if (is.isEmpty() || !isExpected(is)) {
			notifyChange();
			return 0;
		}
		int ex = is.getCount();
		ItemStack sim = is.copyWithCount(1);
		int rest = to.handler.insertItem(to.id, is, true).getCount();
		if (rest >= ex)return 0;
		is = handler.extractItem(id, ex - rest, false);
		if (is.isEmpty())return 0;
		if (!ItemStack.isSameItemSameComponents(is, sim)) {
			ItemStack refused = putBack(is);
			if (!refused.isEmpty())orphans.accept(refused);
			notifyChange();
			return 0;
		}
		int taken = is.getCount();
		ItemStack rem = to.isUsable() ? to.handler.insertItem(to.id, is, false) : is;
		int moved = taken - rem.getCount();
		if (!rem.isEmpty()) {
			if (isUsable())rem = handler.insertItem(id, rem, false);
			if (!rem.isEmpty() && to.isUsable()) {
				int back = rem.getCount();
				rem = to.handler.insertItem(to.id, rem, false);
				moved += back - rem.getCount();
			}
			if (!rem.isEmpty())orphans.accept(rem);
		}
		notifyChange();
		to.notifyChange();
		return moved;
	}

	private void notifyChange() {
		notifier.onSlotChanged(this);
	}

	/** The tracker that handed this slot out. */
	public IChangeNotifier getNotifier() {
		return notifier;
	}

	/**
	 * The position this slot stands for. Unlike the Fabric Transfer API, where an insert-only
	 * destination has no slot view, every NeoForge slot is a fixed index into its handler, so this is
	 * never null; shared code only uses it to know whether a search can continue after this slot.
	 */
	public Object getView() {
		return this;
	}

	protected IItemHandler getHandler() {
		return handler;
	}

	protected int getId() {
		return id;
	}
}
