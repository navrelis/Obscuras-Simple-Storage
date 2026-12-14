package com.obscura.storage.fabric.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.fabric.BlockFilterComponent;
import com.obscura.storage.fabric.StorageModComponents;
import com.obscura.storage.fabric.inventory.FabricBlockInventoryAccess;
import com.obscura.storage.fabric.inventory.FabricFilteredInventoryAccess;
import com.obscura.storage.fabric.inventory.FabricInventoryChangeTracker;
import com.obscura.storage.fabric.inventory.FabricLabelledInventoryAccess;
import com.obscura.storage.fabric.inventory.FabricMultiInventoryAccess;
import com.obscura.storage.fabric.inventory.FabricNetworkHandler;
import com.obscura.storage.fabric.inventory.FabricProxyInventoryAccess;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;
import com.obscura.storage.fabric.inventory.FabricOpenCrateBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.util.Util;

public class FabricStorageHelper implements IStorageHelper {

	@Override
	public Object emptyHandler() {
		return Storage.empty();
	}

	@Override
	public IInventoryChangeTracker emptyTracker() {
		return FabricInventoryChangeTracker.NULL;
	}

	@Override
	public BlockInventoryAccess blockAccess(Runnable onInvalid) {
		return new FabricBlockInventoryAccess();
	}

	@Override
	public MultiInventoryAccess multi() {
		return new FabricMultiInventoryAccess();
	}

	@Override
	public IInventoryAccess filtered(IInventoryAccess access, IFilter filter) {
		return new FabricFilteredInventoryAccess(access, filter);
	}

	@Override
	public IInventoryAccess labelled(IInventoryAccess access, FrameLabel label) {
		return new FabricLabelledInventoryAccess(access, label);
	}

	@Override
	public IInventoryAccess proxy(IInventoryAccess access) {
		return new FabricProxyInventoryAccess(access);
	}

	@Override
	public boolean isNetworkHandler(Object handler) {
		return handler instanceof FabricNetworkHandler;
	}

	@Override
	public boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return ItemStorage.SIDED.find(level, pos, state, null, side) != null;
	}

	@Override
	public Object storageIdentity(IInventoryAccess access) {
		return FabricMultiInventoryAccess.storageIdentity(access);
	}

	@Override
	public List<Object> sidedSlots(IInventoryAccess access) {
		return FabricMultiInventoryAccess.sidedSlots(access);
	}

	@Override
	public boolean isSlotEmpty(Object slot) {
		return FabricMultiInventoryAccess.isSlotEmpty(slot);
	}

	@Override
	public Set<StoredItemStack> contents(Level level, BlockPos pos, Direction side) {
		Storage<ItemVariant> st = ItemStorage.SIDED.find(level, pos, side);
		if (st == null)return null;
		Set<StoredItemStack> set = new HashSet<>();
		Util.stream(st.iterator()).filter(s -> !s.isResourceBlank()).forEach(s -> set.add(new StoredItemStack(s.getResource().toStack(), 1)));
		return set;
	}

	@Override
	public OpenCrateBlockEntity crate(BlockPos pos, BlockState state) {
		return new FabricOpenCrateBlockEntity(pos, state);
	}

	@Override
	public BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		if (be == null)return null;
		BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(be);
		if (comp == null)return null;
		return comp.getFilter(make);
	}

	@Override
	public void removeBlockFilterAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null)return;
		BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(be);
		if (comp != null) {
			comp.remove(level, pos);
		}
	}
}
