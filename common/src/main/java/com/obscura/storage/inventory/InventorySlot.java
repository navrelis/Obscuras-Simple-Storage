package com.obscura.storage.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.IInventoryAccess.IChangeNotifier;

/** A slot a change tracker handed out; the loader moves the items. */
public abstract class InventorySlot {
	/** Server thread only, see {@link #orphan}. */
	private static final List<ItemStack> ORPHANS = new ArrayList<>();
	private final IChangeNotifier notifier;

	protected InventorySlot(IChangeNotifier notifier) {
		this.notifier = notifier;
	}

	public abstract ItemStack getStack();

	/** Inserts {@code stack} and returns what did not fit. */
	public abstract ItemStack insert(ItemStack stack);

	/** Takes up to {@code amount} items out of this slot. */
	public abstract ItemStack extract(int amount);

	/**
	 * Moves up to {@code amount} items into {@code to} and returns how many arrived there (0 when nothing
	 * moved). Items that neither side takes go to {@code orphans}, which a loader with transactions never calls.
	 */
	public abstract int transferCount(int amount, InventorySlot to, Consumer<ItemStack> orphans);

	/** {@link #transferCount} with whatever neither side takes as an {@link #orphan}: the caller must collect it. */
	public boolean transferTo(int amount, InventorySlot to) {
		return transferCount(amount, to, InventorySlot::orphan) > 0;
	}

	/** The position this slot stands for, null when a search can't continue after it (a Fabric insert destination). */
	public abstract Object getView();

	/** The tracker that handed this slot out. */
	public IChangeNotifier getNotifier() {
		return notifier;
	}

	/** Asked before every step that moves items. */
	protected boolean isUsable() {
		return notifier.isUsable(this);
	}

	protected void notifyChange() {
		notifier.onSlotChanged(this);
	}

	/**
	 * Items that came out of an inventory but are not what was asked for and could not be put back. Whoever started
	 * the extraction and has a place in the world collects them with {@link #takeOrphans} in the same call (in a
	 * finally block) and drops them, so they never vanish. On Fabric a slot always extracts the resource it holds,
	 * so only the shared merge checks can hand on an orphan; on NeoForge also a handler that broke its own simulation.
	 */
	public static void orphan(ItemStack stack) {
		if (stack.isEmpty())return;
		StorageMod.LOGGER.warn("{} came out of an inventory but could not be used or put back, handing it on", stack);
		ORPHANS.add(stack);
	}

	/** The {@link #orphan}s since the last call, and forgets them. */
	public static List<ItemStack> takeOrphans() {
		if (ORPHANS.isEmpty())return List.of();
		List<ItemStack> l = new ArrayList<>(ORPHANS);
		ORPHANS.clear();
		return l;
	}
}
