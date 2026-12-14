package com.obscura.storage.block.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.doctor.NetworkDoctor;
import com.obscura.storage.doctor.NetworkStats;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.InventorySlot;
import com.obscura.storage.inventory.NetworkInventory;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.TargetExclusion;
import com.obscura.storage.menu.ExtractorMenu;
import com.obscura.storage.util.FilterAmount;
import com.obscura.storage.util.FilterBlockLogic;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.util.FilterBlockStatus;

/**
 * Extractor, the reverse of the Exporter: pulls matching items out of the inventory in front (through
 * the face that touches the Extractor, so a furnace below gives only its output) into the network
 * behind, slot to slot, one item or up to one stack of one item type per operation. A redstone signal
 * stops it.
 *
 * <p>The block in front may itself be network storage. Its slots are never used as destinations
 * ({@link TargetExclusion#forFilterBlock}), so a chest in front is not moved into itself; nor are network
 * members that are machines (a furnace a Cable Connector or Proxy faces).
 */
public class ExtractorBlockEntity extends AbstractFilterBlockEntity {
	public static final String AMOUNT_TAG = "Amount";
	/** {@link #moveInto}: the network has no destination for the item. */
	private static final int NO_ROOM = -1;
	/** A network that had no room is asked again this often, see {@link #idleRecheckTicks()}. */
	private static final int FULL_NETWORK_RECHECK_TICKS = 100;

	private final NetworkInventory frontCache = new NetworkInventory();
	private FilterAmount amount = FilterAmount.STACK;
	/** The inventory in front for the running attempt, resolved by {@link #prepare()}. */
	private IInventoryAccess front;
	/** The last search found matching items the network had no room for. */
	private boolean networkRefused;

	public ExtractorBlockEntity(BlockPos pos, BlockState state) {
		super(Content.extractorBE.get(), pos, state);
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.putByte(AMOUNT_TAG, (byte) amount.ordinal());
	}

	@Override
	public void loadAdditional(ValueInput input) {
		CompoundTag nbtIn = ValueTags.read(input);
		super.loadAdditional(input);
		amount = nbtIn.contains(AMOUNT_TAG) ? FilterAmount.byId(nbtIn.getByteOr(AMOUNT_TAG, (byte) 0), FilterAmount.STACK) : FilterAmount.STACK;
	}

	public FilterAmount getAmount() {
		return amount;
	}

	public void setAmount(FilterAmount amount) {
		this.amount = amount;
		resetSearch();
		setChanged();
	}

	@Override
	protected void onPositionsChanged() {
		frontCache.onLoad(level, frontPos, getFacing().getOpposite(), this);
		front = null;
		super.onPositionsChanged();
	}

	@Override
	protected boolean claimRun() {
		return FilterBlockLogic.exporterMayRun(isPowered());
	}

	@Override
	protected boolean prepare() {
		front = null;
		if (!level.isLoaded(frontPos))return false;
		IInventoryAccess f = frontCache.getAccess(level, frontPos);
		if (!frontCache.isValid())return false;
		front = f;
		return true;
	}

	@Override
	protected long targetChange() {
		return front.tracker().getChangeTracker(level);
	}

	@Override
	protected int idleRecheckTicks() {
		return networkRefused ? FULL_NETWORK_RECHECK_TICKS : 0;
	}

	@Override
	protected NetworkStats doctorStatsOf(IInventoryAccess source) {
		NetworkStats s = NetworkDoctor.statsOf(source);
		return s != null ? s : NetworkDoctor.statsOf(front);
	}

	/** {@code network} is the base class's source: the network behind, here the destination. */
	@Override
	protected boolean operate(IInventoryAccess network, IInventoryChangeTracker nt) {
		IInventoryChangeTracker ft = front.tracker();
		InventorySlot slot = takeResume();
		if (slot == null)networkRefused = false;
		TargetExclusion exclusion = null;
		ItemStack type = ItemStack.EMPTY;
		int max = 1, moved = 0;
		for (int visits = 0; ; visits++) {
			if (visits >= MAX_SLOT_VISITS) {
				if (moved == 0)setResume(slot);
				break;
			}
			slot = ft.findSlotAfter(slot, filter, false, false);
			if (slot == null)break;
			if (exclusion == null) {
				exclusion = TargetExclusion.forFilterBlock(network, front, level);
				if (exclusion.isAll())return false;
			}
			ItemStack cur = slot.getStack();
			if (cur.isEmpty() || !filter.test(cur))continue;
			if (!type.isEmpty() && !ItemStack.isSameItemSameComponents(type, cur))continue;
			// A copy: a slot may hand out its live stack, which changes when items are moved out of it
			ItemStack ref = cur.copyWithCount(1);
			if (type.isEmpty())max = FilterBlockLogic.batchSize(amount, ref.getMaxStackSize());
			int n = moveInto(slot, ref, Math.min(max - moved, cur.getCount()), nt, exclusion);
			if (n > 0) {
				type = ref;
				moved += n;
				if (moved >= max)break;
			} else if (n == NO_ROOM) {
				networkRefused = true;
				if (!type.isEmpty())break;
			}
		}
		return moved > 0;
	}

	/**
	 * Moves up to {@code want} items of {@code from} (which holds {@code type}) into the network, into as
	 * many destination slots as it takes, never into a slot of the block in front. Simulate-then-move per
	 * slot pair, never extract-then-insert.
	 *
	 * @return the number of items that arrived; {@link #NO_ROOM} when the network has no place for this item
	 */
	private int moveInto(InventorySlot from, ItemStack type, int want, IInventoryChangeTracker nt, TargetExclusion exclusion) {
		int moved = 0, used = 0;
		InventorySlot dest = null;
		for (int i = 0; i < MAX_SLOT_VISITS && used < FilterBlockLogic.MAX_BATCH && moved < want; i++) {
			StoredItemStack rest = new StoredItemStack(type, want - moved);
			dest = dest == null ? nt.findSlotDest(rest) : nt.findSlotDestAfter(dest, rest, false);
			if (dest == null)break;
			if (exclusion.excludes(dest))continue;
			used++;
			moved += from.transferCount(want - moved, dest, this::dropAtBlock);
		}
		return used == 0 ? NO_ROOM : moved;
	}

	@Override
	protected FilterBlockStatus blockedStatus() {
		return isPowered() ? FilterBlockStatus.STOPPED_BY_REDSTONE : null;
	}

	@Override
	protected boolean hasTarget() {
		if (!level.isLoaded(frontPos))return false;
		frontCache.getAccess(level, frontPos);
		return frontCache.isValid();
	}

	@Override
	protected String getMenuKey() {
		return "extractor";
	}

	@Override
	public AbstractContainerMenu createMenu(int id, Inventory inv, Player player) {
		return new ExtractorMenu(id, inv, this);
	}
}
