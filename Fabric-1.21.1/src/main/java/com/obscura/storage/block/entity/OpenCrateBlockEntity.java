package com.obscura.storage.block.entity;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.storage.base.SidedStorageBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.util.ComparatorOutput;
import com.obscura.storage.util.RedstoneSignals;
import com.obscura.storage.util.TickerUtil.OnLoadListener;
import com.obscura.storage.util.TickerUtil.TickableServer;

public class OpenCrateBlockEntity extends BlockEntity implements SidedStorageBlockEntity, TickableServer, OnLoadListener, ComparatorOutput.Source {
	private List<ItemEntity> items = new ArrayList<>();
	private Handler handler = new Handler();
	private AABB cachedAABB;
	private Direction cachedFacing;
	private final ComparatorOutput comparator = new ComparatorOutput();
	/** Inserted items that could not be added to the world because of an exception: saved, and tried again later. */
	private final List<ItemStack> unspawned = new ArrayList<>();

	public OpenCrateBlockEntity(BlockPos pos, BlockState state) {
		super(Content.openCrateBE.get(), pos, state);
	}

	@Override
	public void onLoad() {
		if (level != null && !level.isClientSide) {
			refreshCachedAABB();
		}
	}

	private void refreshCachedAABB() {
		BlockState state = level.getBlockState(worldPosition);
		Direction f = state.getValue(BlockStateProperties.FACING);
		if (f != cachedFacing) {
			cachedFacing = f;
			BlockPos p = worldPosition.relative(f);
			cachedAABB = new AABB(p);
		}
	}

	/** The dropped items in front of the crate like a chest: every item entity is a slot, out of 27. */
	@Override
	public int getComparatorSignal() {
		return RedstoneSignals.entityFill(items);
	}

	@Override
	public void updateServer() {
		if(level.getGameTime() % 5 == (worldPosition.hashCode() & 0x7FFFFFFF) % 5){
			refreshCachedAABB();
			items = level.getEntitiesOfClass(ItemEntity.class, cachedAABB);
			comparator.tick(level, worldPosition, this::getComparatorSignal);
		}
		if(!unspawned.isEmpty() && level.getGameTime() % 100 == 0 && unspawned.removeIf(this::spawn))setChanged();
	}

	/**
	 * Drops the stack in front of the crate.
	 *
	 * @return false when that failed with an exception and the entity is not in the world, the stack still has to be dropped
	 */
	private boolean spawn(ItemStack stack) {
		BlockState state = level.getBlockState(worldPosition);
		Direction f = Direction.UP;
		if(state.getBlock() == Content.openCrate.get())f = state.getValue(BlockStateProperties.FACING);
		BlockPos p = worldPosition.relative(f);
		ItemEntity entityitem = new ItemEntity(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, stack);
		entityitem.setDefaultPickUpDelay();
		entityitem.setDeltaMovement(Vec3.ZERO);
		try {
			level.addFreshEntity(entityitem);
		} catch (RuntimeException e) {
			StorageMod.LOGGER.error("Failed to drop {} in front of the Open Crate at {}", stack, worldPosition, e);
			// Entity listeners run after the entity was added: it is there (or already used up again)
			if(!stack.isEmpty() && !entityitem.isRemoved() && level.getEntity(entityitem.getId()) != entityitem)return false;
		}
		items.add(entityitem);
		return true;
	}

	@Override
	protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.saveAdditional(tag, provider);
		if(!unspawned.isEmpty()) {
			ListTag list = new ListTag();
			unspawned.forEach(s -> list.add(s.save(provider)));
			tag.put("unspawned", list);
		}
	}

	@Override
	protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
		super.loadAdditional(tag, provider);
		unspawned.clear();
		for (Tag t : tag.getList("unspawned", Tag.TAG_COMPOUND))
			ItemStack.parse(provider, t).ifPresent(unspawned::add);
	}

	@Override
	public Storage<ItemVariant> getItemStorage(Direction side) {
		return handler;
	}

	/**
	 * What the current transaction takes from each item entity, for all crates: several crates can have the same
	 * entity in front of them. Empty outside of a transaction, so no entity is kept in memory.
	 */
	private static final class Takes extends SnapshotParticipant<Map<ItemEntity, Integer>> {
		private Map<ItemEntity, Integer> takes = new IdentityHashMap<>();

		@Override
		protected Map<ItemEntity, Integer> createSnapshot() {
			return new IdentityHashMap<>(takes);
		}

		@Override
		protected void readSnapshot(Map<ItemEntity, Integer> snapshot) {
			takes = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			Map<ItemEntity, Integer> committed = takes;
			takes = new IdentityHashMap<>();
			committed.forEach((entity, count) -> {
				entity.getItem().split(count);
				try {
					if(entity.getItem().isEmpty())entity.discard();
				} catch (RuntimeException e) {
					// An entity listener failed. The items are already taken, the caller must get them
					StorageMod.LOGGER.error("Failed to remove {}, an Open Crate took its items", entity, e);
				}
			});
		}
	}

	private static final Takes TAKES = new Takes();

	private class Handler extends SnapshotParticipant<List<ItemStack>> implements Storage<ItemVariant> {
		private List<ItemStack> spawns = new ArrayList<>();

		@Override
		protected List<ItemStack> createSnapshot() {
			return new ArrayList<>(spawns);
		}

		@Override
		protected void readSnapshot(List<ItemStack> snapshot) {
			spawns = snapshot;
		}

		@Override
		protected void onFinalCommit() {
			// Cleared first, so the next commit can't repeat them. The items were already taken from the caller:
			// an exception would only make it think they were not, so spawn() logs it.
			List<ItemStack> committed = spawns;
			spawns = new ArrayList<>();
			for (ItemStack stack : committed) {
				if(!spawn(stack)) {
					unspawned.add(stack);
					setChanged();
				}
			}
		}

		@Override
		public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			if (maxAmount < 1 || resource.isBlank() || !unspawned.isEmpty()) return 0;
			// One entity per insert, at most one full stack: a plain (int) cast of the long amount
			// could produce oversized or negative stacks.
			ItemStack spawn = resource.toStack();
			int amount = (int) Math.min(maxAmount, spawn.getMaxStackSize());
			if (amount < 1) return 0;
			spawn.setCount(amount);
			updateSnapshots(transaction);
			spawns.add(spawn);
			return amount;
		}

		@Override
		public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
			if (maxAmount < 1)return 0;
			long ext = 0;
			for (ItemEntity e : new ArrayList<>(items)) {
				if(resource.matches(e.getItem()) && e.isAlive()) {
					ext += extract0(e, clampToInt(maxAmount - ext), transaction);
					if(ext == maxAmount)break;
				}
			}
			return ext;
		}

		/** Long.MAX_VALUE is a valid request amount, (int) would turn it into -1. */
		private static int clampToInt(long amount) {
			return (int) Math.min(amount, Integer.MAX_VALUE);
		}

		private long extract0(ItemEntity ent, int maxAmount, TransactionContext transaction) {
			if (maxAmount < 1)return 0;
			if (ent == null)return 0;
			// Subtract what this transaction already takes from the entity (also through other crates)
			int available = ent.getItem().getCount() - TAKES.takes.getOrDefault(ent, 0);
			if (available <= 0) return 0;
			TAKES.updateSnapshots(transaction);
			int count = Math.min(maxAmount, available);
			TAKES.takes.merge(ent, count, Integer::sum);
			return count;
		}

		@Override
		public Iterator<StorageView<ItemVariant>> iterator() {
			return items.stream().filter(ItemEntity::isAlive).map(item -> (StorageView<ItemVariant>) new StorageView<ItemVariant>() {

				@Override
				public long extract(ItemVariant resource, long maxAmount, TransactionContext transaction) {
					if(!item.isAlive() || !resource.matches(item.getItem()))return 0L;
					return extract0(item, clampToInt(maxAmount), transaction);
				}

				@Override
				public boolean isResourceBlank() {
					return item.getItem().isEmpty();
				}

				@Override
				public ItemVariant getResource() {
					return ItemVariant.of(item.getItem());
				}

				@Override
				public long getAmount() {
					return item.getItem().getCount();
				}

				@Override
				public long getCapacity() {
					return 64;
				}
			}).iterator();
		}
	}
}
