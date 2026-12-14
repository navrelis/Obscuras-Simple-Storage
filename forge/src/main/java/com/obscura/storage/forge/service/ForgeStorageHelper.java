package com.obscura.storage.forge.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;

import com.obscura.storage.forge.ForgeBlockFilters;
import com.obscura.storage.forge.inventory.ForgeBlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeFilteredInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeInventoryChangeTracker;
import com.obscura.storage.forge.inventory.ForgeLabelledInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeMultiInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeNetworkHandler;
import com.obscura.storage.forge.inventory.ForgeProxyInventoryAccess;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;
import com.obscura.storage.forge.inventory.ForgeCrateContainer;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.platform.services.IStorageHelper;

public class ForgeStorageHelper implements IStorageHelper {

	@Override
	public Object emptyHandler() {
		return EmptyHandler.INSTANCE;
	}

	@Override
	public IInventoryChangeTracker emptyTracker() {
		return ForgeInventoryChangeTracker.NULL;
	}

	@Override
	public BlockInventoryAccess blockAccess(Runnable onInvalid) {
		return new ForgeBlockInventoryAccess(onInvalid);
	}

	@Override
	public MultiInventoryAccess multi() {
		return new ForgeMultiInventoryAccess();
	}

	@Override
	public IInventoryAccess filtered(IInventoryAccess access, IFilter filter) {
		return new ForgeFilteredInventoryAccess(access, filter);
	}

	@Override
	public IInventoryAccess labelled(IInventoryAccess access, FrameLabel label) {
		return new ForgeLabelledInventoryAccess(access, label);
	}

	@Override
	public IInventoryAccess proxy(IInventoryAccess access) {
		return new ForgeProxyInventoryAccess(access);
	}

	@Override
	public boolean isNetworkHandler(Object handler) {
		return handler instanceof ForgeNetworkHandler;
	}

	@Override
	public boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return handlerAt(level, pos, side) != null;
	}

	@Override
	public Object storageIdentity(IInventoryAccess access) {
		return ForgeMultiInventoryAccess.storageIdentity(access);
	}

	@Override
	public List<Object> sidedSlots(IInventoryAccess access) {
		return ForgeMultiInventoryAccess.sidedSlots(access);
	}

	@Override
	public boolean isSlotEmpty(Object slot) {
		return ForgeMultiInventoryAccess.isSlotEmpty(slot);
	}

	@Override
	public Set<StoredItemStack> contents(Level level, BlockPos pos, Direction side) {
		IItemHandler ih = handlerAt(level, pos, side);
		if (ih == null)return null;
		Set<StoredItemStack> set = new HashSet<>();
		for (int i = 0; i < ih.getSlots(); i++) {
			ItemStack s = ih.getStackInSlot(i);
			if (!s.isEmpty())set.add(new StoredItemStack(s));
		}
		return set;
	}

	@Override
	public OpenCrateBlockEntity crate(BlockPos pos, BlockState state) {
		return new ForgeCrateContainer(pos, state);
	}

	@Override
	public BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		return ForgeBlockFilters.get(be, make);
	}

	@Override
	public void removeBlockFilterAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		BlockFilter filter = ForgeBlockFilters.get(be, false);
		if (filter == null)return;
		filter.dropContents(level, pos);
		ForgeBlockFilters.remove(be);
		be.setChanged();
		BlockFilter.bumpConfigEpoch();
	}

	/** The block entity's item handler capability, else the vanilla container at the position. */
	private static IItemHandler handlerAt(Level level, BlockPos pos, Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		IItemHandler h = be != null ? be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null) : null;
		if (h != null)return h;
		return ForgeBlockInventoryAccess.containerAt(level, pos, side);
	}
}
