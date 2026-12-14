package com.obscura.storage.neoforge.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import com.obscura.storage.neoforge.transfer.IItemHandler;
import com.obscura.storage.neoforge.transfer.EmptyItemHandler;

import com.obscura.storage.neoforge.transfer.TransferItemHandler;
import com.obscura.storage.neoforge.BlockFilterAttachment;
import com.obscura.storage.neoforge.inventory.NeoForgeBlockInventoryAccess;
import com.obscura.storage.neoforge.inventory.NeoForgeFilteredInventoryAccess;
import com.obscura.storage.neoforge.inventory.NeoForgeInventoryChangeTracker;
import com.obscura.storage.neoforge.inventory.NeoForgeLabelledInventoryAccess;
import com.obscura.storage.neoforge.inventory.NeoForgeMultiInventoryAccess;
import com.obscura.storage.neoforge.inventory.NeoForgeNetworkHandler;
import com.obscura.storage.neoforge.inventory.NeoForgeProxyInventoryAccess;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;
import com.obscura.storage.neoforge.inventory.NeoForgeCrateContainer;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.platform.services.IStorageHelper;

public class NeoForgeStorageHelper implements IStorageHelper {

	@Override
	public Object emptyHandler() {
		return EmptyItemHandler.INSTANCE;
	}

	@Override
	public IInventoryChangeTracker emptyTracker() {
		return NeoForgeInventoryChangeTracker.NULL;
	}

	@Override
	public BlockInventoryAccess blockAccess(Runnable onInvalid) {
		return new NeoForgeBlockInventoryAccess(onInvalid);
	}

	@Override
	public MultiInventoryAccess multi() {
		return new NeoForgeMultiInventoryAccess();
	}

	@Override
	public IInventoryAccess filtered(IInventoryAccess access, IFilter filter) {
		return new NeoForgeFilteredInventoryAccess(access, filter);
	}

	@Override
	public IInventoryAccess labelled(IInventoryAccess access, FrameLabel label) {
		return new NeoForgeLabelledInventoryAccess(access, label);
	}

	@Override
	public IInventoryAccess proxy(IInventoryAccess access) {
		return new NeoForgeProxyInventoryAccess(access);
	}

	@Override
	public boolean isNetworkHandler(Object handler) {
		return handler instanceof NeoForgeNetworkHandler;
	}

	@Override
	public boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction side) {
		return level.getCapability(Capabilities.Item.BLOCK, pos, state, null, side) != null;
	}

	@Override
	public Object storageIdentity(IInventoryAccess access) {
		return NeoForgeMultiInventoryAccess.storageIdentity(access);
	}

	@Override
	public List<Object> sidedSlots(IInventoryAccess access) {
		return NeoForgeMultiInventoryAccess.sidedSlots(access);
	}

	@Override
	public boolean isSlotEmpty(Object slot) {
		return NeoForgeMultiInventoryAccess.isSlotEmpty(slot);
	}

	@Override
	public Set<StoredItemStack> contents(Level level, BlockPos pos, Direction side) {
		IItemHandler ih = TransferItemHandler.of(level, pos, side, level.getCapability(Capabilities.Item.BLOCK, pos, side));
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
		return new NeoForgeCrateContainer(pos, state);
	}

	@Override
	public BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		if (be == null || (!make && !be.hasData(NeoForgeRegistryHelper.BLOCK_FILTER)))return null;
		return be.getData(NeoForgeRegistryHelper.BLOCK_FILTER).getFilter();
	}

	@Override
	public void removeBlockFilterAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null || !be.hasData(NeoForgeRegistryHelper.BLOCK_FILTER))return;
		BlockFilterAttachment f = be.getData(NeoForgeRegistryHelper.BLOCK_FILTER);
		f.getFilter().dropContents(level, pos);
		be.removeData(NeoForgeRegistryHelper.BLOCK_FILTER);
		be.setChanged();
		BlockFilter.bumpConfigEpoch();
	}
}
