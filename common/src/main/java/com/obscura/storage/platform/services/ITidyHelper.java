package com.obscura.storage.platform.services;

import net.minecraft.world.item.ItemStack;

import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.platform.Services;
import com.obscura.storage.tidy.MoveResult;
import com.obscura.storage.tidy.SlotSink;

import it.unimi.dsi.fastutil.objects.Object2IntMap;

/** The loader's slot level access for Tidy; the facade is {@code inventory.TidyIO}, where each method is described. */
public interface ITidyHelper {
	ITidyHelper INSTANCE = Services.load(ITidyHelper.class);

	Object2IntMap<Object> newKeyMap();

	Object freeze(Object key);

	ItemStack prototype(Object key);

	int snapshot(BlockInventoryAccess base, SlotSink sink);

	int freeSlots(BlockInventoryAccess base);

	MoveResult move(IInventoryAccess src, BlockInventoryAccess srcBase, int srcSlot, ItemStack expect, int amount,
			IInventoryAccess dst, BlockInventoryAccess dstBase, int dstSlot, IInventoryAccess overflow);
}
