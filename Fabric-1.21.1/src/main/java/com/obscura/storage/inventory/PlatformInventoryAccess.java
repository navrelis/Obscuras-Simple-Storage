package com.obscura.storage.inventory;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import net.fabricmc.fabric.api.lookup.v1.block.BlockApiCache;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;

import com.obscura.storage.StorageModComponents;
import com.obscura.storage.util.IValidInfo;

public interface PlatformInventoryAccess extends IInventoryAccess {
	public static final PlatformInventoryAccess EMPTY = new PlatformInventoryAccess() {

		@Override
		public IInventoryChangeTracker tracker() {
			return InventoryChangeTracker.NULL;
		}

		@Deprecated
		@Override
		public Storage<ItemVariant> get() {
			return Storage.empty();
		}

		@Override
		public ItemStack pullMatchingStack(ItemStack st, long max) {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack pushStack(ItemStack stack) {
			return stack;
		}

		@Override
		public int getFreeSlotCount() {
			return 0;
		}

		@Override
		public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
			return this;
		}
	};

	public static class BlockInventoryAccess implements PlatformInventoryAccess {
		private BlockApiCache<Storage<ItemVariant>, Direction> cache;
		private Direction d;
		private IInventoryChangeTracker.Delegate tracker = new IInventoryChangeTracker.Delegate();
		/**
		 * The one tracker this access owns, for storages that do not carry their own.
		 *
		 * <p>It must NOT be looked up by Storage identity: Fabric hands out a fresh wrapper per
		 * lookup for several common block types - a {@code CombinedSlottedStorage} for vanilla
		 * double chests, and a {@code SidedInventoryStorageImpl} (whose {@code parts} are freshly
		 * allocated too) for every {@code WorldlyContainer} queried with a direction, i.e. furnaces,
		 * hoppers, droppers, dispensers and brewing stands. Keying on any of those objects creates a
		 * new tracker with an empty {@code lastItems} every tick, which then reports "everything
		 * changed" forever. Owning the tracker per access is immune to every such wrapper class,
		 * present and future, because the accumulated state is tied to the block face instead.
		 */
		private InventoryChangeTracker ownTracker;
		private long lastCheck;
		private Storage<ItemVariant> storageCache;
		/** The block entity {@link #storageCache} was found for (null for none), and the block state then (a double chest can become a single one). */
		private BlockEntity storageBlockEntity;
		private BlockState storageState;
		/**
		 * The other half of the double chest {@link #storageCache} covers, else null. Put back in the same tick, it
		 * leaves this half's block entity and block state as they were.
		 */
		private BlockEntity storageOtherHalf;

		// OPT-019: Cached slot counts
		private int cachedSlotCount = -1;
		private int cachedFreeSlotCount = -1;
		private long slotCountCheckTime = -1;

		@Deprecated
		@Override
		public Storage<ItemVariant> get() {
			var c = cache;
			// Checked before every lookup, which could load the chunk
			if (c == null || fullChunk(c.getWorld(), c.getPos()) == null)return null;
			// Never reuse the storage of a block that was removed, replaced or changed since, not even in the same tick.
			// The BlockApiCache drops a removed block entity at once, so this only compares, it does not look up again.
			BlockEntity be = c.getBlockEntity();
			BlockState state = be != null ? be.getBlockState() : c.getWorld().getBlockState(c.getPos());
			BlockPos other = otherHalfPos(c.getPos(), state);
			if (other != null && fullChunk(c.getWorld(), other) == null)return null;
			if (c.getWorld().getGameTime() == lastCheck && be == storageBlockEntity && state == storageState
					&& (storageOtherHalf == null || !storageOtherHalf.isRemoved())) {
				return storageCache;
			}
			Storage<ItemVariant> sv = c.find(d);
			lastCheck = c.getWorld().getGameTime();
			storageCache = sv;
			storageBlockEntity = be;
			storageState = state;
			storageOtherHalf = sv != null && other != null ? otherHalf(c.getWorld(), other) : null;
			return sv;
		}

		/**
		 * The chunk at {@code pos}, or null when it is not completely loaded. Above ticket level 33 a chunk can stay in
		 * memory, but the game no longer marks it as unsaved ({@code hasChunk} is its own check for that), so items
		 * moved there would be lost or doubled. Never loads a chunk or waits for one.
		 */
		private static LevelChunk fullChunk(ServerLevel level, BlockPos pos) {
			int x = pos.getX() >> 4, z = pos.getZ() >> 4;
			return level.getChunkSource().hasChunk(x, z) ? level.getChunkSource().getChunkNow(x, z) : null;
		}

		/** The position of the other half when {@code state} is half of a double chest, else null. */
		private static BlockPos otherHalfPos(BlockPos pos, BlockState state) {
			if (!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE)return null;
			return pos.relative(ChestBlock.getConnectedDirection(state));
		}

		private static BlockEntity otherHalf(ServerLevel level, BlockPos other) {
			LevelChunk chunk = fullChunk(level, other);
			return chunk != null && chunk.getBlockEntity(other, LevelChunk.EntityCreationType.IMMEDIATE) instanceof ChestBlockEntity o ? o : null;
		}

		/** What the current storage belongs to, see {@link PlatformInventoryAccess#sourceOf}; null when {@link #get} did not look it up here (a subclass). */
		private Object source() {
			Storage<ItemVariant> s = get();
			return s == null || storageState == null ? null : new Source(storageState.getBlock(), storageBlockEntity, storageOtherHalf);
		}

		private record Source(Block block, BlockEntity blockEntity, BlockEntity otherHalf) {}

		@Override
		public IInventoryChangeTracker tracker() {
			var itemHandler = get();
			if (itemHandler == null) {
				tracker.setDelegate(InventoryChangeTracker.NULL);
			} else if (itemHandler instanceof IChangeTrackerAccess a) {
				// Storages that carry their own tracker keep using it.
				tracker.setDelegate(a.tracker());
			} else {
				if (ownTracker == null)ownTracker = new InventoryChangeTracker(itemHandler) {

					@Override
					protected void followAccess() {
						refresh(BlockInventoryAccess.this.get());
					}

					@Override
					protected Object source() {
						return sourceOf(BlockInventoryAccess.this);
					}
				};
				else ownTracker.refresh(itemHandler);
				tracker.setDelegate(ownTracker);
			}
			return tracker;
		}

		/**
		 * Makes the next {@link #get()} look the Storage up again instead of reusing the one found
		 * earlier this tick. Tidy calls it before every move: a block broken or replaced since then
		 * (same tick) must not be read from or written into. The lookup itself goes through the
		 * BlockApiCache, which drops a removed block entity's storage.
		 */
		public void invalidateTickCache() {
			lastCheck = Long.MIN_VALUE;
			storageCache = null;
		}

		public void onLoad(Level level, BlockPos p, Direction d, IValidInfo inventoryConnectorBlockEntity) {
			cache = BlockApiCache.create(ItemStorage.SIDED, (ServerLevel) level, p);
			this.d = d;
		}

		public static boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction direction) {
			return ItemStorage.SIDED.find(level, pos, state, null, direction) != null;
		}

		public boolean exists() {
			return get() != null;
		}

		/** The block this access reads from, or null when it is not bound to one. */
		public BlockPos getPos() {
			var c = cache;
			return c != null ? c.getPos() : null;
		}

		/** The level of {@link #getPos()}, or null when this access is not bound to a block. */
		public Level getLevel() {
			var c = cache;
			return c != null ? c.getWorld() : null;
		}

		@Override
		public int getSlotCount() {
			ensureSlotCountsCached();
			return cachedSlotCount;
		}

		@Override
		public int getFreeSlotCount() {
			ensureSlotCountsCached();
			return cachedFreeSlotCount;
		}

		private void ensureSlotCountsCached() {
			var c = cache;
			long time = c != null ? c.getWorld().getGameTime() : -1;
			if (slotCountCheckTime != time) {
				Storage<ItemVariant> h = get();
				if (h == null) {
					cachedSlotCount = 0;
					cachedFreeSlotCount = 0;
				} else {
					int cnt = 0, em = 0;
					for (StorageView<ItemVariant> slot : h) {
						cnt++;
						if (slot.isResourceBlank()) em++;
					}
					cachedSlotCount = cnt;
					cachedFreeSlotCount = em;
				}
				slotCountCheckTime = time;
			}
		}

		@Override
		public void markInvalid() {
			cache = null;
			storageCache = null;
			// Drop the accumulated lastItems with the access: this face is no longer part of the
			// network, and a later reuse must not diff against a removed block's contents.
			ownTracker = null;
		}

		@Override
		public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
			if (get() instanceof IProxy p) {
				if (dejaVu.add(p)) {
					return p.getRootHandler(dejaVu);
				} else {
					return this;
				}
			}
			return this;
		}

		protected void onInvalid() {
		}
	}

	/**
	 * What {@code access} reads from in the end, behind filters, labels and proxies: equal as long as it is the same
	 * block entity (and the same other half of a double chest). Never compares storages or their views, both can be new
	 * objects on every lookup. Null for a network, or when there is nothing.
	 */
	static Object sourceOf(IInventoryAccess access) {
		return access.getRootHandler(Collections.newSetFromMap(new IdentityHashMap<>())) instanceof BlockInventoryAccess b ? b.source() : null;
	}

	@Deprecated
	@Override
	Storage<ItemVariant> get();

	@Override
	default int getFreeSlotCount() {
		Storage<ItemVariant> h = get();
		if (h == null)return 0;
		int em = 0;
		for (StorageView<ItemVariant> slot : h) {
			if (slot.isResourceBlank())em++;
		}
		return em;
	}

	@Override
	default int getSlotCount() {
		Storage<ItemVariant> h = get();
		if (h == null)return 0;
		int cnt = 0;
		for (StorageView<ItemVariant> slot : h)cnt++;
		return cnt;
	}

	public static BlockFilter getBlockFilterAt(Level level, BlockPos pos, boolean make) {
		return getBlockFilter(level.getBlockEntity(pos), make);
	}

	public static BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		if (be == null)return null;
		BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(be);
		if (comp == null)return null;
		return comp.getFilter(make);
	}

	public static void removeBlockFilterAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null)return;
		BlockFilterComponent comp = StorageModComponents.BLOCK_FILTER.getNullable(be);
		if (comp != null) {
			comp.remove(level, pos);
		}
	}
}
