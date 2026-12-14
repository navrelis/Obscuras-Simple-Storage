package com.obscura.storage.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.Content;
import com.obscura.storage.doctor.NetworkStats;
import com.obscura.storage.menu.ExtractorMenu;
import com.obscura.storage.util.FilterAmount;
import com.obscura.storage.oldstorage.FilterBlockAccess;
import com.obscura.storage.util.FilterBlockLogic;
import com.obscura.storage.util.FilterBlockStatus;
import com.obscura.storage.oldstorage.TargetExclusion;

/**
 * Extractor, the reverse of the Exporter: pulls matching items out of the inventory in front (through
 * the face that touches the Extractor, so a furnace above gives only its output) into the network
 * behind, one item or up to one stack of one item type per operation. A redstone signal stops it.
 *
 * <p>The block in front may itself be network storage. Its slots are never used as destinations
 * ({@link TargetExclusion#forFilterBlock}), so a chest in front is not moved into itself; nor are network
 * members that are machines (a furnace a Cable Connector or Proxy faces).
 */
public class ExtractorBlockEntity extends AbstractFilterBlockEntity {
	public static final String AMOUNT_TAG = "Amount";
	/** A network that had no room is asked again this often, see {@link #idleRecheckTicks()}. */
	private static final int FULL_NETWORK_RECHECK_TICKS = 100;

	/** The inventory in front, where the items come from; the base class's source is the network behind, the destination. */
	private final FilterBlockAccess front = new FilterBlockAccess(this::dropAtBlock);
	private FilterAmount amount = FilterAmount.STACK;
	/** The last search found matching items the network had no room for. */
	private boolean networkRefused;

	public ExtractorBlockEntity(BlockPos pos, BlockState state) {
		super(Content.extractorTile.get(), pos, state);
	}

	@Override
	public void saveAdditional(CompoundTag compound) {
		super.saveAdditional(compound);
		compound.putByte(AMOUNT_TAG, (byte) amount.ordinal());
	}

	@Override
	public void load(CompoundTag nbtIn) {
		super.load(nbtIn);
		amount = nbtIn.contains(AMOUNT_TAG) ? FilterAmount.byId(nbtIn.getByte(AMOUNT_TAG), FilterAmount.STACK) : FilterAmount.STACK;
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
		front.bind(level, worldPosition, frontPos, getFacing().getOpposite());
		super.onPositionsChanged();
	}

	@Override
	public void onNeighborChanged(BlockPos pos) {
		super.onNeighborChanged(pos);
		if (pos.equals(frontPos))front.invalidate();
	}

	@Override
	public boolean isOnNetwork(NetworkStats network) {
		if (super.isOnNetwork(network))return true;
		return network != null && updatePositions() && hasTarget() && front.stats() == network;
	}

	@Override
	protected boolean claimRun() {
		return FilterBlockLogic.exporterMayRun(isPowered());
	}

	@Override
	protected boolean prepare() {
		return hasTarget();
	}

	@Override
	protected boolean targetChanged(int maxAge) {
		return front.changedFor(filter, maxAge);
	}

	@Override
	protected void markTarget() {
		front.markSeen();
	}

	@Override
	protected int idleRecheckTicks() {
		return networkRefused ? FULL_NETWORK_RECHECK_TICKS : 0;
	}

	@Override
	protected NetworkStats doctorStats() {
		NetworkStats s = source.stats();
		return s != null ? s : front.stats();
	}

	@Override
	protected boolean operate() {
		int moved = front.extractTo(source, filter, amount);
		networkRefused = front.wasRefused();
		return moved > 0;
	}

	@Override
	protected FilterBlockStatus blockedStatus() {
		return isPowered() ? FilterBlockStatus.STOPPED_BY_REDSTONE : null;
	}

	@Override
	protected boolean hasTarget() {
		return level.isLoaded(frontPos) && front.resolve();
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
