package com.obscura.storage.forge.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.BlockFilterData;
import com.obscura.storage.forge.inventory.ForgeBlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeFilteredInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeLabelledInventoryAccess;
import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.forge.inventory.ForgeInventoryChangeTracker;
import com.obscura.storage.forge.inventory.ForgeMultiInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeNetworkHandler;
import com.obscura.storage.forge.inventory.ForgeProxyInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.oldstorage.ItemHandlers;
import com.obscura.storage.platform.services.IStorageHelper;

/** Forge side of the item storage service. */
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
		return ForgeBlockInventoryAccess.find(level, pos, side) != null;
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
		IItemHandler st = ItemHandlers.find(level, pos, side);
		if(st == null)return null;
		Set<StoredItemStack> set = new HashSet<>();
		ItemHandlers.forEach(st, (s, c) -> {
			if(!s.isEmpty())set.add(new StoredItemStack(s));
			return true;
		});
		return set;
	}

	@Override
	public BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		if (be == null || !(be.getLevel() instanceof ServerLevel level))return null;
		return BlockFilterData.get(level).getFilterAt(level, be.getBlockPos(), make);
	}

	@Override
	public void removeBlockFilterAt(Level level, BlockPos pos) {
		if (level instanceof ServerLevel)BlockFilterData.get(level).removeFilterAt(level, pos);
	}
}
