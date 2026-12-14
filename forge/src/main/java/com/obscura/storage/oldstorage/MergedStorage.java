package com.obscura.storage.oldstorage;

import com.obscura.storage.inventory.FrameLabel;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.PlatformFilteredInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.util.RedstoneSignals;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;

import net.minecraftforge.items.IItemHandler;

import com.obscura.storage.StorageMod;
import com.obscura.storage.doctor.NetworkStats;
import com.obscura.storage.util.Priority;

/**
 * The inventories of a network as one {@link IItemHandler} (Forge twin of the Fabric MergedStorage).
 *
 * <p>Slots are numbered part after part; the part offsets are recomputed by {@link #refresh()}
 * (after every network scan and before every snapshot read), a part that shrank in between just
 * reports its missing slots as empty. Bulk operations ({@link ItemHandlers}) walk the parts directly
 * instead of going through the global slot numbers.
 */
import it.unimi.dsi.fastutil.objects.Object2LongMap;
import it.unimi.dsi.fastutil.objects.Object2LongMaps;

public class MergedStorage implements IItemHandler {
	private final Set<IItemHandler> dupCheck = new HashSet<>();
	public List<IItemHandler> parts = new ArrayList<>();
	/** Block position each part came from, when the builder knew it (Item Locator). Keyed by identity, cleared with the parts. */
	private final Map<IItemHandler, BlockPos> positions = new IdentityHashMap<>();
	/** offsets[i] = first slot of part i, offsets[parts.size()] = slot count. */
	private int[] offsets = new int[] {0};
	private boolean sizesDirty = true;
	private boolean calling;
	private static boolean warnedRecursion;
	private StorageSnapshot snapshot;
	/** Network Doctor timing window of the network this storage is the inventory of, null when it is not attributed to any. */
	private NetworkStats doctorStats;
	/** Parts {@link #add} rejected as duplicates since the last {@link #clear}, for the Network Doctor. */
	private int duplicatesSkipped;
	private long fillVersion = Long.MIN_VALUE;
	private int fillSlots = -1, fillSignal;
	/** Oldest network snapshot a comparator accepts, in ticks. */
	private static final int FILL_MAX_AGE = 4;

	/** Set for the view of a new engine network, see {@link #of}. */
	private MultiInventoryAccess net;
	private int syncedVersion;
	/** The part made for each access of the network, so it stays the same object while the access is a member. */
	private Map<IInventoryAccess, IItemHandler> partCache = new IdentityHashMap<>();
	/** The block access behind each part of a view. */
	private final Map<IItemHandler, BlockInventoryAccess> blocks = new IdentityHashMap<>();
	/** A level of a member, for its game time: slot counts of a view are read again every tick. */
	private Level clock;
	private long sizesTime;

	public MergedStorage() {
	}

	/** The view of a new engine network for the devices on the old engine. There is one per network, and it follows its members. */
	public static MergedStorage of(MultiInventoryAccess net) {
		MergedStorage m = (MergedStorage) net.getView();
		if(m == null) {
			m = new MergedStorage();
			m.net = net;
			m.syncedVersion = net.getMemberVersion() - 1;
			net.setView(m);
		}
		m.sync();
		return m;
	}

	/** Takes over the members of the network when they changed. Iterators in flight keep the old list. */
	private void sync() {
		if(net == null || syncedVersion == net.getMemberVersion())return;
		syncedVersion = net.getMemberVersion();
		Map<IInventoryAccess, IItemHandler> old = partCache;
		partCache = new IdentityHashMap<>();
		List<IItemHandler> list = new ArrayList<>();
		positions.clear();
		blocks.clear();
		clock = null;
		for (IInventoryAccess a : net.getConnected()) {
			IItemHandler part = part(a, old);
			list.add(part);
			BlockInventoryAccess block = blockAccessOf(a);
			if(block != null) {
				blocks.put(part, block);
				BlockPos pos = block.getPos();
				if(pos != null)positions.put(part, pos);
				if(clock == null)clock = block.getLevel();
			}
		}
		parts = list;
		sizesDirty = true;
	}

	private IItemHandler part(IInventoryAccess a, Map<IInventoryAccess, IItemHandler> old) {
		IItemHandler part = partCache.get(a);
		if(part != null)return part;
		part = old.get(a);
		if(a instanceof PlatformFilteredInventoryAccess f) {
			IItemHandler inner = part(f.getActualInventory(), old);
			if(part == null)part = filtered(inner, f.getFilter());
		} else if(a instanceof FrameLabel.Labelled l && l.getLabelledStorage() instanceof IInventoryAccess labelled) {
			IItemHandler inner = part(labelled, old);
			if(part == null)part = new LabelledStorage(inner, l.getLabel());
		} else if(part == null) {
			part = new LivePart(a);
		}
		partCache.put(a, part);
		return part;
	}

	/** One view per block filter, so Tidy still sees every rule. Only the innermost keep-last one holds an item back. */
	private static IItemHandler filtered(IItemHandler part, IFilter filter) {
		List<IFilter> filters = filter instanceof IFilter.MultiFilter mf ? mf.getFilters() : List.of(filter);
		boolean kept = false;
		for (IFilter f : filters) {
			f.getItemPred().updateState();
			part = new FilteredStorage(part, f.getItemPred(), f.isKeepLast() && !kept) {
				@Override
				public Priority getFilterPriority() {
					// The priority can change without a new access being made
					return f.getPriority();
				}
			};
			kept |= f.isKeepLast();
		}
		return part;
	}

	private static BlockInventoryAccess blockAccessOf(IInventoryAccess a) {
		while (true) {
			if(a instanceof PlatformFilteredInventoryAccess f)a = f.getActualInventory();
			else if(a instanceof FrameLabel.Labelled l && l.getLabelledStorage() instanceof IInventoryAccess labelled)a = labelled;
			else return a instanceof BlockInventoryAccess block ? block : null;
		}
	}

	/** The level of the block behind {@code part}, or null when this storage does not know it (not a view of a network). */
	@Nullable
	public Level levelOf(Object part) {
		BlockInventoryAccess block = blocks.get(part);
		return block != null ? block.getLevel() : null;
	}

	public Collection<IItemHandler> getStorages() {
		sync();
		return parts;
	}

	public void add(IItemHandler storage) {
		add(storage, null);
	}

	/**
	 * Adds a part and remembers the block it came from. When {@code storage} is itself a merged
	 * storage, its parts are added with the positions it knows.
	 */
	public void add(IItemHandler storage, @Nullable BlockPos pos) {
		if(storage == this || storage == null)return;
		if(storage instanceof MergedStorage str) {
			for (IItemHandler part : new ArrayList<>(str.getStorages())) {
				BlockInventoryAccess block = str.blocks.get(part);
				if(block != null)blocks.put(part, block);
				add(part, str.positions.get(part));
			}
			return;
		}
		if(dupCheck.add(storage)) {
			this.parts.add(storage);
			if(pos != null)positions.put(storage, pos.immutable());
			sizesDirty = true;
		} else {
			duplicatesSkipped++;
		}
	}

	/** {@link #getPosition} for loader neutral code (the Tidy button): {@code part} is a member of {@link #getStorages()}. */
	@Nullable
	public BlockPos positionOf(Object part) {
		return positions.get(part);
	}

	/** Read-only: the block {@code part} was added for, or null when unknown. */
	@Nullable
	public BlockPos getPosition(IItemHandler part) {
		return positions.get(part);
	}

	/**
	 * Item totals of everything merged here, shared by every reader of this network (terminals, level
	 * emitters). Readers refresh it with the age they can accept, see {@link StorageSnapshot#refresh}.
	 */
	public StorageSnapshot getSnapshot() {
		if(snapshot == null)snapshot = new StorageSnapshot();
		return snapshot;
	}

	/** This network's Network Doctor timing window, null when its work is not attributed to any. */
	public NetworkStats getDoctorStats() {
		return net != null ? net.getDoctorStats() : doctorStats;
	}

	public void setDoctorStats(NetworkStats doctorStats) {
		this.doctorStats = doctorStats;
	}

	/** Parts offered to {@link #add} that were already there since the last {@link #clear}. */
	public int getDuplicatesSkipped() {
		return duplicatesSkipped;
	}

	/** Members labelled by glow item frames (Frame Labels), also behind a cable connector's own filter. For the Network Doctor. */
	public int countLabelled() {
		sync();
		int n = 0;
		for (IItemHandler part : parts) {
			IItemHandler a = part;
			for (int i = 0; i < 8 && a != null; i++) {
				if (a instanceof FrameLabel.Labelled) {
					n++;
					break;
				}
				a = a instanceof FilteredStorage f ? f.getBacking() : null;
			}
		}
		return n;
	}

	/**
	 * How full the whole network is as a comparator signal (see {@link RedstoneSignals#fill}): the
	 * stored items, each as a fraction of its max stack size, out of the slot count. The value is cached
	 * and only recomputed when the shared snapshot changed (which it re-reads at most every few ticks for
	 * all readers), so asking every tick costs next to nothing.
	 */
	public int getFillSignal(Level level) {
		StorageSnapshot s = getSnapshot();
		s.refresh(this, level.getGameTime(), FILL_MAX_AGE);
		if(s.getVersion() != fillVersion || s.getSlotCount() != fillSlots) {
			fillVersion = s.getVersion();
			fillSlots = s.getSlotCount();
			float sum = 0;
			boolean any = false;
			for (Object2LongMap.Entry<ItemKey> e : Object2LongMaps.fastIterable(s.counts())) {
				long n = e.getLongValue();
				if(n <= 0)continue;
				any = true;
				sum += RedstoneSignals.slotFill(n, e.getKey().getItem().getMaxStackSize());
			}
			fillSignal = RedstoneSignals.fill(sum, any, s.getSlotCount());
		}
		return fillSignal;
	}

	public void clear() {
		parts.clear();
		dupCheck.clear();
		positions.clear();
		blocks.clear();
		duplicatesSkipped = 0;
		sizesDirty = true;
	}

	/** Recomputes the slot offsets of the parts. */
	public void refresh() {
		if(!enter())return;
		try {
			int[] off = new int[parts.size() + 1];
			int total = 0;
			for (int i = 0; i < parts.size(); i++) {
				off[i] = total;
				int s = parts.get(i).getSlots();
				if(s > 0)total += s;
			}
			off[parts.size()] = total;
			offsets = off;
			sizesDirty = false;
		} finally {
			exit();
		}
	}

	/** Recursion guard: false when this storage is already being accessed further up the stack (a network connected to itself). */
	boolean enter() {
		if(calling) {
			if(!warnedRecursion) {
				warnedRecursion = true;
				StorageMod.LOGGER.warn("Recursive inventory connector access detected (a network is connected to itself); it is skipped. Further occurrences are not logged.");
			}
			return false;
		}
		calling = true;
		sync();
		return true;
	}

	void exit() {
		calling = false;
	}

	private void checkSizes() {
		sync();
		if(clock != null && clock.getGameTime() != sizesTime) {
			sizesTime = clock.getGameTime();
			sizesDirty = true;
		}
		if(sizesDirty)refresh();
	}

	@Override
	public int getSlots() {
		checkSizes();
		return offsets[offsets.length - 1];
	}

	/** Index of the part holding {@code slot}, or -1. */
	private int partOf(int slot) {
		checkSizes();
		int[] off = offsets;
		int n = off.length - 1;
		if(slot < 0 || slot >= off[n])return -1;
		int i = Arrays.binarySearch(off, 0, n, slot);
		if(i < 0)i = -i - 2;
		// Parts without slots share their offset with the next part
		while(i + 1 < n && off[i + 1] == slot)i++;
		return i < parts.size() ? i : -1;
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		int p = partOf(slot);
		if(p < 0 || !enter())return ItemStack.EMPTY;
		try {
			IItemHandler h = parts.get(p);
			int local = slot - offsets[p];
			return local < h.getSlots() ? h.getStackInSlot(local) : ItemStack.EMPTY;
		} finally {
			exit();
		}
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		int p = partOf(slot);
		if(p < 0 || !enter())return stack;
		try {
			IItemHandler h = parts.get(p);
			int local = slot - offsets[p];
			return local < h.getSlots() ? h.insertItem(local, stack, simulate) : stack;
		} finally {
			exit();
		}
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		int p = partOf(slot);
		if(p < 0 || !enter())return ItemStack.EMPTY;
		try {
			IItemHandler h = parts.get(p);
			int local = slot - offsets[p];
			return local < h.getSlots() ? h.extractItem(local, amount, simulate) : ItemStack.EMPTY;
		} finally {
			exit();
		}
	}

	@Override
	public int getSlotLimit(int slot) {
		int p = partOf(slot);
		if(p < 0 || !enter())return 0;
		try {
			IItemHandler h = parts.get(p);
			int local = slot - offsets[p];
			return local < h.getSlots() ? h.getSlotLimit(local) : 0;
		} finally {
			exit();
		}
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		int p = partOf(slot);
		if(p < 0 || !enter())return false;
		try {
			IItemHandler h = parts.get(p);
			int local = slot - offsets[p];
			return local < h.getSlots() && h.isItemValid(local, stack);
		} finally {
			exit();
		}
	}
}
