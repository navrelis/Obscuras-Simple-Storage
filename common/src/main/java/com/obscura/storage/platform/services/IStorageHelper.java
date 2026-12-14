package com.obscura.storage.platform.services;

import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.block.entity.OpenCrateBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.platform.Services;

/**
 * The loader's item storages. A "handler" is what its API hands out for a block: {@code Storage<ItemVariant>} on
 * Fabric, {@code IItemHandler} on NeoForge.
 */
public interface IStorageHelper {
	IStorageHelper INSTANCE = Services.load(IStorageHelper.class);

	/** The handler without slots. */
	Object emptyHandler();

	/** The tracker of an inventory that isn't there. */
	IInventoryChangeTracker emptyTracker();

	/** An access to one face of a block, unbound until its onLoad. */
	default BlockInventoryAccess blockAccess() {
		return blockAccess(() -> {});
	}

	/** @param onInvalid called when the block's inventory may have changed; only by loaders that report it, never on Fabric */
	BlockInventoryAccess blockAccess(Runnable onInvalid);

	/** An empty network. */
	MultiInventoryAccess multi();

	IInventoryAccess filtered(IInventoryAccess access, IFilter filter);

	IInventoryAccess labelled(IInventoryAccess access, FrameLabel label);

	/** {@code access} for other mods' use, safe against a target that leads back to itself. */
	IInventoryAccess proxy(IInventoryAccess access);

	/** Whether {@code handler} is the one the mod's own blocks expose; it is an IProxy then. */
	boolean isNetworkHandler(Object handler);

	boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction side);

	/**
	 * Stable identity of the physical inventory a plain access points at, or null when it has none (or when the access
	 * wraps or filters its target, in which case two accesses over the same inventory are legitimately different and
	 * must both be kept). Compared by identity.
	 */
	Object storageIdentity(IInventoryAccess access);

	/**
	 * The underlying slots a plain (unfiltered, unproxied) access to a sided block exposes, or null for any other
	 * access. Opaque, compared by identity; {@link #isSlotEmpty} reads them.
	 */
	List<Object> sidedSlots(IInventoryAccess access);

	/** Whether a slot returned by {@link #sidedSlots} is empty. */
	boolean isSlotEmpty(Object slot);

	/** The different items in the inventory at this face of a block, for the Polymorphic Filter; null = no inventory. */
	Set<StoredItemStack> contents(Level level, BlockPos pos, Direction side);

	/** The Open Crate block entity with the loader's item storage. */
	OpenCrateBlockEntity crate(BlockPos pos, BlockState state);

	/** The Configurator settings stored with {@code be}; null when there are none and {@code make} is false, or when it can't have any. */
	BlockFilter getBlockFilter(BlockEntity be, boolean make);

	void removeBlockFilterAt(Level level, BlockPos pos);
}
