package com.obscura.storage.fabric.inventory;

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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

import com.obscura.storage.inventory.IChangeTrackerAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess;
import com.obscura.storage.util.DoubleChests;
import com.obscura.storage.util.IValidInfo;

public class FabricBlockInventoryAccess extends BlockInventoryAccess implements FabricInventoryAccess {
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
	private FabricInventoryChangeTracker ownTracker;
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
		if (c == null || fullChunk(c.getLevel(), c.getPos()) == null)return null;
		// Never reuse the storage of a block that was removed, replaced or changed since, not even in the same tick.
		// The BlockApiCache drops a removed block entity at once, so this only compares, it does not look up again.
		BlockEntity be = c.getBlockEntity();
		BlockState state = be != null ? be.getBlockState() : c.getLevel().getBlockState(c.getPos());
		BlockPos other = otherHalfPos(c.getPos(), state);
		if (other != null && fullChunk(c.getLevel(), other) == null)return null;
		if (c.getLevel().getGameTime() == lastCheck && be == storageBlockEntity && state == storageState
				&& (storageOtherHalf == null || !storageOtherHalf.isRemoved())) {
			return storageCache;
		}
		Storage<ItemVariant> sv = c.find(d);
		lastCheck = c.getLevel().getGameTime();
		storageCache = sv;
		storageBlockEntity = be;
		storageState = state;
		storageOtherHalf = sv != null && other != null ? otherHalf(c.getLevel(), other) : null;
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
		return DoubleChests.otherHalfPos(pos, state);
	}

	private static BlockEntity otherHalf(ServerLevel level, BlockPos other) {
		LevelChunk chunk = fullChunk(level, other);
		return chunk != null ? chunk.getBlockEntity(other, LevelChunk.EntityCreationType.IMMEDIATE) : null;
	}

	/** What the current storage belongs to, see {@link FabricInventoryAccess#sourceOf}; null when {@link #get} did not look it up here (a subclass). */
	Object source() {
		Storage<ItemVariant> s = get();
		return s == null || storageState == null ? null : new Source(storageState.getBlock(), storageBlockEntity, storageOtherHalf);
	}

	private record Source(Block block, BlockEntity blockEntity, BlockEntity otherHalf) {}

	@Override
	public IInventoryChangeTracker tracker() {
		var itemHandler = get();
		if (itemHandler == null) {
			tracker.setDelegate(FabricInventoryChangeTracker.NULL);
		} else if (itemHandler instanceof IChangeTrackerAccess a) {
			// Storages that carry their own tracker keep using it.
			tracker.setDelegate(a.tracker());
		} else {
			if (ownTracker == null)ownTracker = new FabricInventoryChangeTracker(itemHandler) {

				@Override
				protected void followAccess() {
					refresh(FabricBlockInventoryAccess.this.get());
				}

				@Override
				protected Object source() {
					return FabricInventoryAccess.sourceOf(FabricBlockInventoryAccess.this);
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
	@Override
	public void invalidateTickCache() {
		lastCheck = Long.MIN_VALUE;
		storageCache = null;
	}

	@Override
	public void onLoad(Level level, BlockPos p, Direction d, IValidInfo inventoryConnectorBlockEntity) {
		cache = BlockApiCache.create(ItemStorage.SIDED, (ServerLevel) level, p);
		this.d = d;
	}

	@Override
	public BlockPos getPos() {
		var c = cache;
		return c != null ? c.getPos() : null;
	}

	@Override
	public Level getLevel() {
		var c = cache;
		return c != null ? c.getLevel() : null;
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
		long time = c != null ? c.getLevel().getGameTime() : -1;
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
}
