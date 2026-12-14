package com.obscura.storage.forge.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.oldstorage.MergedStorage;
import net.minecraftforge.items.wrapper.EmptyHandler;
import java.util.Set;

import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.IItemHandler;

import com.obscura.storage.inventory.IInventoryAccess.IInventory;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IProxy;

public class ForgeNetworkHandler implements IItemHandler, IProxy, com.obscura.storage.oldstorage.IProxy {
	private IInventory access;

	private IItemHandler getP() {
		return access.getInventoryAccess().getPlatformHandler();
	}

	public ForgeNetworkHandler(IInventory access) {
		this.access = access;
	}

	@Override
	public int getSlots() {
		return getP().getSlots();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return getP().getStackInSlot(slot);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return getP().insertItem(slot, stack, simulate);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		return getP().extractItem(slot, amount, simulate);
	}

	@Override
	public int getSlotLimit(int slot) {
		return getP().getSlotLimit(slot);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return getP().isItemValid(slot, stack);
	}

	/** What the old engine finds behind this handler: the view of the network, or the plain inventory it stands for. */
	@Override
	public IItemHandler get() {
		IInventoryAccess root = access.getInventoryAccess().getRootHandler(Collections.newSetFromMap(new IdentityHashMap<>()));
		if (root instanceof MultiInventoryAccess net)return MergedStorage.of(net);
		IItemHandler handler = root.getPlatformHandler();
		// Proxies facing each other: following them would never end
		return handler instanceof com.obscura.storage.oldstorage.IProxy ? EmptyHandler.INSTANCE : handler;
	}

	@Override
	public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
		return access.getInventoryAccess().getRootHandler(dejaVu);
	}
}
