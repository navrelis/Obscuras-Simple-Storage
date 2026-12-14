package com.obscura.storage.forge.inventory;

import com.obscura.storage.util.Compat;
import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import com.obscura.storage.inventory.IInventoryAccess.IChangeNotifier;
import com.obscura.storage.inventory.InventorySlot;

public class ForgeInventorySlot extends InventorySlot {
	private final IItemHandler handler;
	private final int id;
	/**
	 * The item (with its components) this slot was handed out for, null for an empty slot. A tracker finds
	 * slots by what it remembers, and the slot may hold something else by the time it is taken from.
	 */
	private final ItemStack expected;

	public ForgeInventorySlot(IItemHandler h, IChangeNotifier notifier, int i) {
		this(h, notifier, i, null);
	}

	public ForgeInventorySlot(IItemHandler h, IChangeNotifier notifier, int i, ItemStack expected) {
		super(notifier);
		this.handler = h;
		this.id = i;
		this.expected = expected;
	}

	@Override
	public ItemStack getStack() {
		return handler.getStackInSlot(id);
	}

	/** Whether {@code is} is the item this slot was handed out for. */
	private boolean isExpected(ItemStack is) {
		return expected == null || ItemStack.isSameItemSameTags(is, expected);
	}

	/**
	 * Takes up to {@code amount} of the item this slot was handed out for, never anything else. The handler
	 * (with the filter and the live keep-last limit when filtered) simulates first; when it would give nothing or
	 * another item, the tracker takes the slot's live contents in and nothing is taken. Should the real extraction
	 * still give another item, it goes back into the handler, and whatever the handler refuses becomes an
	 * {@link #orphan}.
	 */
	@Override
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

	@Override
	public ItemStack insert(ItemStack stack) {
		if (!isUsable())return stack;
		int c = stack.getCount();
		ItemStack is = handler.insertItem(id, stack, false);
		if (c != is.getCount())notifyChange();
		return is;
	}

	/**
	 * {@link #isUsable} is asked again after every step that can change the world: there are no transactions.
	 * Simulates, then moves up to {@code amount} items into {@code to} and returns how many arrived
	 * there (0 when nothing moved). An item other than the simulated one never reaches {@code to}, it
	 * goes back into this handler. Whatever the destination refuses after all goes back to this slot;
	 * if even that fails (IItemHandler has no transactions) the rest is handed to {@code orphans}, so
	 * the caller can keep it from vanishing.
	 */
	@Override
	public int transferCount(int amount, InventorySlot dest, Consumer<ItemStack> orphans) {
		ForgeInventorySlot to = (ForgeInventorySlot) dest;
		if (amount <= 0 || !isUsable() || !to.isUsable())return 0;
		ItemStack is = handler.extractItem(id, amount, true);
		if (is.isEmpty() || !isExpected(is)) {
			notifyChange();
			return 0;
		}
		int ex = is.getCount();
		ItemStack sim = Compat.copyWithCount(is, 1);
		int rest = to.handler.insertItem(to.id, is, true).getCount();
		if (rest >= ex)return 0;
		is = handler.extractItem(id, ex - rest, false);
		if (is.isEmpty())return 0;
		if (!ItemStack.isSameItemSameTags(is, sim)) {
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

	/**
	 * The position this slot stands for. Unlike the Fabric Transfer API, where an insert-only
	 * destination has no slot view, every Forge slot is a fixed index into its handler, so this is
	 * never null; shared code only uses it to know whether a search can continue after this slot.
	 */
	@Override
	public Object getView() {
		return this;
	}

	public IItemHandler getHandler() {
		return handler;
	}

	public int getId() {
		return id;
	}
}
