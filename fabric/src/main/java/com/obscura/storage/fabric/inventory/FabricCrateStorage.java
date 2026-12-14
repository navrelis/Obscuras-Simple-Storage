package com.obscura.storage.fabric.inventory;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.TransactionContext;
import net.fabricmc.fabric.api.transfer.v1.transaction.base.SnapshotParticipant;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.OpenCrateBlockEntity;

/** The item storage of one Open Crate; each crate keeps the same object for its whole life. */
public class FabricCrateStorage extends SnapshotParticipant<List<ItemStack>> implements Storage<ItemVariant> {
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

	private final OpenCrateBlockEntity crate;
	private List<ItemStack> spawns = new ArrayList<>();

	public FabricCrateStorage(OpenCrateBlockEntity crate) {
		this.crate = crate;
	}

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
		committed.forEach(crate::drop);
	}

	@Override
	public long insert(ItemVariant resource, long maxAmount, TransactionContext transaction) {
		if (maxAmount < 1 || resource.isBlank() || crate.isBlocked()) return 0;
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
		for (ItemEntity e : new ArrayList<>(crate.items())) {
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
		return crate.items().stream().filter(ItemEntity::isAlive).map(item -> (StorageView<ItemVariant>) new StorageView<ItemVariant>() {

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
