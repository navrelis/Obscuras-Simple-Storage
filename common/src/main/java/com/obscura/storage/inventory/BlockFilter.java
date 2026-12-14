package com.obscura.storage.inventory;

import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import com.google.common.collect.MapMaker;

import com.obscura.storage.StorageTags;
import com.obscura.storage.api.MultiblockInventoryAPI;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.inventory.filter.ItemFilter;
import com.obscura.storage.inventory.filter.ItemPredicate;
import com.obscura.storage.item.IItemFilter;
import com.obscura.storage.migration.LegacyData;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.util.BlockFaceReference;
import com.obscura.storage.util.Priority;

public class BlockFilter implements IFilter {
	private BlockPos pos;
	/** The block entity this filter is saved with; null for one that is only read. */
	private final BlockEntity holder;
	private Direction side;
	private Set<BlockPos> connected;
	public SimpleContainer filter = new SimpleContainer(1) {
		@Override
		public void setChanged() {
			markFilterDirty();
		}
	};
	/** Copy of the filter item when it was loaded or last changed, see {@link #markItemChanged}. */
	private ItemStack knownItem = ItemStack.EMPTY;
	private boolean skip, keepLast;
	private Priority priority;
	private ItemFilter itemFilter = ItemFilter.TRUE;
	private boolean filterNeedsUpdate = true;
	private boolean multiblockFilled;
	/**
	 * One wrapper per input access, by identity. A filter usually covers several inventories (a
	 * filtered connector, a multiblock), and a single-entry cache rebuilt the wrapper, and with it
	 * the tracker's whole state, on every scan as soon as it was used for two of them. Both keys and
	 * values are weak: a wrapper strongly references its input, so a strong value would keep the
	 * weak key alive forever. The wrapper stays reachable through the connector using it.
	 */
	private final Map<IInventoryAccess, IInventoryAccess> wrapCache = new MapMaker().weakKeys().weakValues().makeMap();
	/** Wrappers made by {@link #wrapWithoutPriority}, same rules as {@link #wrapCache}. */
	private final Map<IInventoryAccess, IInventoryAccess> wrapCacheNoPriority = new MapMaker().weakKeys().weakValues().makeMap();
	/** This filter without its priority, what {@link #wrapWithoutPriority} wraps with. */
	private final IFilter noPriorityView = new IFilter() {
		@Override
		public ItemPredicate getItemPred() {
			return BlockFilter.this.getItemPred();
		}

		@Override
		public boolean isKeepLast() {
			return BlockFilter.this.isKeepLast();
		}

		@Override
		public Priority getPriority() {
			return Priority.NORMAL;
		}
	};
	private boolean wrapDirty = true;
	/**
	 * Bumped by any change to any BlockFilter (created, loaded, edited, removed). Connectors check
	 * it to rescan right away after a configuration change instead of waiting for their heartbeat.
	 */
	private static volatile int configEpoch;

	public BlockFilter(BlockPos pos) {
		this(pos, null);
	}

	public BlockFilter(BlockEntity holder) {
		this(holder.getBlockPos(), holder);
	}

	private BlockFilter(BlockPos pos, BlockEntity holder) {
		this.pos = pos;
		this.holder = holder;
		side = Direction.DOWN;
		priority = Priority.NORMAL;
		connected = new HashSet<>();
		connected.add(pos);
		bumpConfigEpoch();
	}

	public static int getConfigEpoch() {
		return configEpoch;
	}

	public static void bumpConfigEpoch() {
		configEpoch++;
	}

	/**
	 * Marks the chunk of the block entity this filter is saved with, whichever block was clicked: a chunk that
	 * is not marked is not saved, not even when the server stops. Call it whenever the saved data changes.
	 * Never loads a chunk. A filter whose block entity is gone is not saved any more.
	 */
	public void markUnsaved() {
		if (holder == null || holder.isRemoved() || !(holder.getLevel() instanceof ServerLevel level))return;
		LevelChunk chunk = level.getChunkSource().getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
		if (chunk != null)chunk.markUnsaved();
	}

	/** Like {@link #markUnsaved}, if the filter item or its settings changed: containers also report clicks without a change. */
	public void markItemChanged() {
		ItemStack item = filter.getItem(0);
		if (ItemStack.matches(knownItem, item))return;
		knownItem = item.copy();
		markUnsaved();
	}

	/** To change them, use {@link #addConnected}, {@link #removeConnected} or {@link #clearConnected}. */
	public Set<BlockPos> getConnectedBlocks() {
		return connected;
	}

	public BlockPos getMainPos() {
		return pos;
	}

	public Direction getSide() {
		return side;
	}

	public void serialize(ValueOutput output) {
		ValueOutput.ValueOutputList conn = output.childrenList("connected");
		connected.forEach(e -> {
			ValueOutput t = conn.addChild();
			t.putInt("x", e.getX() - pos.getX());
			t.putInt("y", e.getY() - pos.getY());
			t.putInt("z", e.getZ() - pos.getZ());
		});
		output.putBoolean("skip", skip);
		output.putString("side", side.getSerializedName());
		if (!filter.getItem(0).isEmpty())
			output.store("filter", ItemStack.CODEC, filter.getItem(0));
		output.putInt("priority", priority.ordinal());
		output.putBoolean("keepLast", keepLast);
	}

	public void deserializeNBT(HolderGetter.Provider provider, CompoundTag tag) {
		tag.getListOrEmpty("connected").compoundStream().forEach(t -> {
			int x = t.getIntOr("x", 0) + pos.getX();
			int y = t.getIntOr("y", 0) + pos.getY();
			int z = t.getIntOr("z", 0) + pos.getZ();
			connected.add(new BlockPos(x, y, z));
		});
		skip = tag.getBooleanOr("skip", false);
		side = Direction.byName(tag.getStringOr("side", ""));
		// LegacyData: filters converted from the 1.20.1 saved data hold a 1.20.1 item stack
		ItemStack item = LegacyData.parseItemStack(provider, tag.getCompoundOrEmpty("filter"));
		knownItem = item.copy();// Loading is not a change
		filter.setItem(0, item);
		priority = Priority.VALUES[Math.abs(tag.getIntOr("priority", 0)) % Priority.VALUES.length];
		keepLast = tag.getBooleanOr("keepLast", false);
		multiblockFilled = true;
	}

	public void dropContents(LevelAccessor level, BlockPos pos2) {
		if (level instanceof Level lvl && !lvl.isClientSide()) {
			// Not popResource, which deletes it when the game rule doTileDrops is off
			filter.removeAllItems().forEach(f -> Containers.dropItemStack(lvl, pos2.getX(), pos2.getY(), pos2.getZ(), f));
		}
	}

	public IInventoryAccess wrap(Level level, IInventoryAccess acc) {
		return wrap(level, acc, true);
	}

	/**
	 * Like {@link #wrap(Level, IInventoryAccess)} but the result carries the item filter and keep-last
	 * of this filter and NOT its priority. A cable connector uses it for the filter on the block it
	 * points at when the connector has a filter of its own: the connector's priority wins then, and
	 * priorities would otherwise add up when both wrap the same inventory.
	 */
	public IInventoryAccess wrapWithoutPriority(Level level, IInventoryAccess acc) {
		return wrap(level, acc, false);
	}

	private IInventoryAccess wrap(Level level, IInventoryAccess acc, boolean withPriority) {
		ItemStack filter = this.filter.getItem(0);
		if (filterNeedsUpdate || !itemFilter.configMatch(filter)) {
			if (filter.getItem() instanceof IItemFilter f) {
				itemFilter = f.createFilter(new BlockFaceReference(level, pos, side), filter);
			} else
				itemFilter = ItemFilter.TRUE;
			filterNeedsUpdate = false;
			wrapDirty = true;
		}
		if (wrapDirty) {
			wrapCache.clear();
			wrapCacheNoPriority.clear();
			wrapDirty = false;
		}
		Map<IInventoryAccess, IInventoryAccess> cache = withPriority ? wrapCache : wrapCacheNoPriority;
		IInventoryAccess result = cache.get(acc);
		if (result != null)return result;
		IFilter as = withPriority ? this : noPriorityView;
		if (acc instanceof PlatformFilteredInventoryAccess f) {
			MultiFilter mf = new MultiFilter(f.getFilter(), as);
			result = IStorageHelper.INSTANCE.filtered(f.getActualInventory(), mf);
		} else {
			result = IStorageHelper.INSTANCE.filtered(acc, as);
		}
		cache.put(acc, result);
		return result;
	}

	public boolean skip() {
		return skip;
	}

	public static BlockFilter findBlockFilterAt(Level level, BlockPos pos) {
		return BlockPos.betweenClosedStream(new AABB(pos).inflate(8)).
				map(p -> getFilterAt(level, p)).
				filter(p -> p != null && p.getConnectedBlocks().contains(pos)).findFirst().
				orElseGet(() -> {
					if (level.getBlockState(pos).is(StorageTags.INV_CONFIG_SKIP))return null;
					return getOrCreateFilterAt(level, pos);
				});
	}

	public static BlockFilter getFilterAt(Level level, BlockPos pos) {
		return PlatformInventoryAccess.getBlockFilterAt(level, pos, false);
	}

	public static BlockFilter getOrCreateFilterAt(Level level, BlockPos pos) {
		var f = PlatformInventoryAccess.getBlockFilterAt(level, pos, true);
		if (f != null)f.fillMultiblock(level);
		return f;
	}

	@Override
	public Priority getPriority() {
		return priority;
	}

	public void setPriority(Priority priority) {
		if (this.priority != priority)markUnsaved();
		this.priority = priority;
		bumpConfigEpoch();
	}

	@Override
	public ItemPredicate getItemPred() {
		return itemFilter;
	}

	public void setSkip(boolean skip) {
		if (this.skip != skip)markUnsaved();
		this.skip = skip;
		bumpConfigEpoch();
	}

	public void setSide(Direction side) {
		if (this.side != side)markUnsaved();
		this.side = side;
		bumpConfigEpoch();
	}

	public void addConnected(Level level, BlockPos pos) {
		if (!this.pos.equals(pos))
			PlatformInventoryAccess.removeBlockFilterAt(level, pos);
		if (connected.add(pos.immutable()))markUnsaved();
		bumpConfigEpoch();
	}

	/** @return whether the block was connected */
	public boolean removeConnected(BlockPos pos) {
		if (!connected.remove(pos))return false;
		markUnsaved();
		return true;
	}

	/** Only this filter's own block stays connected. */
	public void clearConnected() {
		if (connected.size() == 1 && connected.contains(pos))return;
		connected.clear();
		connected.add(pos);
		markUnsaved();
	}

	@Override
	public boolean isKeepLast() {
		return keepLast;
	}

	public void setKeepLast(boolean keepLast) {
		if (this.keepLast != keepLast)markUnsaved();
		this.keepLast = keepLast;
		bumpConfigEpoch();
	}

	public void markFilterDirty() {
		markItemChanged();
		filterNeedsUpdate = true;
		wrapDirty = true;
		bumpConfigEpoch();
	}

	private void fillMultiblock(Level level) {
		if (multiblockFilled)return;
		MultiblockInventoryAPI.EVENT.invoker().detectMultiblocks(level, pos, level.getBlockState(pos), p -> addConnected(level, p));
		multiblockFilled = true;
		markUnsaved();// Only a new filter gets here
	}

	@Override
	public String toString() {
		return "BlockFilter@" + pos;
	}
}
