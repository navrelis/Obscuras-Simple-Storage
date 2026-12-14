package com.obscura.storage.neoforge.transfer;

import net.minecraft.world.item.ItemStack;
import com.obscura.storage.neoforge.transfer.IItemHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Offers an {@link IItemHandler} as an item capability. It keeps no journal of its own: only for
 * handlers whose changes go through {@link TransferItemHandler}, which nests them in the caller's
 * transaction.
 */
public record LegacyItemHandler(IItemHandler handler) implements ResourceHandler<ItemResource> {

	@Override
	public int size() {
		return handler.getSlots();
	}

	@Override
	public ItemResource getResource(int index) {
		return ItemResource.of(handler.getStackInSlot(index));
	}

	@Override
	public long getAmountAsLong(int index) {
		return handler.getStackInSlot(index).getCount();
	}

	@Override
	public long getCapacityAsLong(int index, ItemResource resource) {
		int limit = handler.getSlotLimit(index);
		return resource.isEmpty() ? limit : Math.min(limit, resource.getMaxStackSize());
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		return handler.isItemValid(index, resource.toStack());
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (resource.isEmpty() || amount <= 0)return 0;
		return amount - handler.insertItem(index, resource.toStack(amount), false).getCount();
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		int done = 0;
		while (done < amount && resource.matches(handler.getStackInSlot(index))) {
			ItemStack got = handler.extractItem(index, amount - done, false);
			if (got.isEmpty())break;
			done += got.getCount();
		}
		return done;
	}
}
