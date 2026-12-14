package com.obscura.storage.inventory;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.platform.services.ITidyHelper;
import com.obscura.storage.tidy.MoveResult;
import com.obscura.storage.tidy.SlotSink;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

/**
 * Tidy's slot level access. How a move stays loss free (a transaction on Fabric, simulate and give back on NeoForge)
 * is described in each loader's {@link ITidyHelper}.
 */
public final class TidyIO {
	private TidyIO() {}

	/** A map for item keys (this loader's item + components key), -1 for a missing one. */
	public static Object2IntMap<Object> newKeyMap() {
		return ITidyHelper.INSTANCE.newKeyMap();
	}

	/** A key that may be kept after the slot changes. */
	public static Object freeze(Object key) {
		return ITidyHelper.INSTANCE.freeze(key);
	}

	/** One item of {@code key}. */
	public static ItemStack prototype(Object key) {
		return ITidyHelper.INSTANCE.prototype(key);
	}

	/**
	 * Reads every slot of the inventory behind {@code base}.
	 *
	 * @return the slot count, -1 when the inventory is gone
	 */
	public static int snapshot(BlockInventoryAccess base, SlotSink sink) {
		return ITidyHelper.INSTANCE.snapshot(base, sink);
	}

	/** Slots of the inventory behind {@code base} that hold nothing, -1 when it is gone. */
	public static int freeSlots(BlockInventoryAccess base) {
		return ITidyHelper.INSTANCE.freeSlots(base);
	}

	/**
	 * Moves up to {@code amount} items from slot {@code srcSlot} of network member {@code src} into member
	 * {@code dst} (slot {@code dstSlot}, or -1 for partial stacks first, then empty slots). The source slot
	 * must still hold {@code expect}'s item and components.
	 *
	 * @param overflow the network, the last place a remainder can go (unused with transactions)
	 */
	public static MoveResult move(IInventoryAccess src, BlockInventoryAccess srcBase, int srcSlot, ItemStack expect, int amount,
			IInventoryAccess dst, BlockInventoryAccess dstBase, int dstSlot, IInventoryAccess overflow) {
		return ITidyHelper.INSTANCE.move(src, srcBase, srcSlot, expect, amount, dst, dstBase, dstSlot, overflow);
	}
}
