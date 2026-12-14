package com.obscura.storage.block.entity;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import com.obscura.storage.Content;
import com.obscura.storage.block.LevelEmitterBlock;
import com.obscura.storage.doctor.INetworkMember;
import com.obscura.storage.doctor.NetworkDoctor;
import com.obscura.storage.doctor.NetworkStats;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.NetworkInventory;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.menu.LevelEmitterMenu;
import com.obscura.storage.migration.LegacyData;
import com.obscura.storage.platform.Platform;
import com.obscura.storage.platform.PlatformBlockEntity;
import com.obscura.storage.util.RedstoneSignals;
import com.obscura.storage.util.ValueTags;
import com.obscura.storage.util.TickerUtil.TickableServer;

public class LevelEmitterBlockEntity extends PlatformBlockEntity implements TickableServer, MenuProvider, INetworkMember {
	private StoredItemStack filter;
	private int count = 1;
	private NetworkInventory topCache = new NetworkInventory();
	private boolean lessThan;
	private boolean analog;
	private Direction cachedFacing;
	private long changeTracker = Long.MIN_VALUE;
	private long lastStateChangeTick = Long.MIN_VALUE;
	private static final int HYSTERESIS_TICKS = 4;
	private final CountCache countCache = new CountCache();

	/**
	 * The last count and what it was taken from. It is reused only while the tracker value, the
	 * tracker that holds the stacks, the access (network connection), the filter, the threshold and
	 * the mode are all the same as then, and nothing changed since the tracker's scan; anything else
	 * counts again. A tracker reports a new value whenever its stacks change, the contract the
	 * terminal relies on to rebuild its list too.
	 */
	public static final class CountCache {
		private boolean valid;
		private long tracker;
		private IInventoryAccess access;
		private IInventoryChangeTracker source;
		private StoredItemStack filter;
		private int count;
		private boolean lessThan, analog;
		private long value;

		/**
		 * How many items matching {@code filter} the stacks of {@code tr} hold. {@code tr} is the tracker of
		 * {@code access}, and {@code tracker} is what its getChangeTracker returned this tick.
		 */
		public long get(Level level, long tracker, IInventoryAccess access, IInventoryChangeTracker tr, StoredItemStack filter, int count, boolean lessThan, boolean analog) {
			IInventoryChangeTracker source = source(tr);
			if (valid && tracker == this.tracker && access == this.access && source == this.source && filter == this.filter
					&& count == this.count && lessThan == this.lessThan && analog == this.analog && tr.unchangedSinceScan(level))return value;
			value = tr.streamWrappedStacks(false)
					.filter(filter::equalItem)
					.mapToLong(StoredItemStack::getQuantity)
					.sum();
			this.tracker = tracker;
			this.access = access;
			this.source = source;
			this.filter = filter;
			this.count = count;
			this.lessThan = lessThan;
			this.analog = analog;
			valid = true;
			return value;
		}

		/** The next {@link #get} counts again. Drops the references to the old network. */
		public void invalidate() {
			valid = false;
			access = null;
			source = null;
			filter = null;
		}

		/** The tracker that holds the stacks: a block's tracker is a Delegate whose target can change. */
		private static IInventoryChangeTracker source(IInventoryChangeTracker tr) {
			while (tr instanceof IInventoryChangeTracker.Delegate d)tr = d.getDelegate();
			return tr;
		}
	}

	public LevelEmitterBlockEntity(BlockPos pos, BlockState state) {
		super(Content.levelEmitterBE.get(), pos, state);
	}

	@Override
	public void updateServer() {
		if (level.getGameTime() % 10 != (worldPosition.hashCode() & 0x7FFFFFFF) % 10)return;
		BlockState state = level.getBlockState(worldPosition);
		int signal = LevelEmitterBlock.signalOf(state);
		int currSignal = 0;
		if(filter != null) {
			Direction facing = state.getValue(LevelEmitterBlock.FACING);
			BlockPos targetPos = worldPosition.relative(facing.getOpposite());
			if (facing != cachedFacing) {
				// The block was rotated in place (same block entity), point the cache at the new face.
				cachedFacing = facing;
				topCache.onLoad(level, targetPos, facing, this);
				countCache.invalidate();
			}
			IInventoryAccess access = topCache.getAccess(level, targetPos);
			NetworkStats stats = NetworkDoctor.statsOf(access);
			long t0 = NetworkDoctor.begin(stats);
			long counter;
			try {
				IInventoryChangeTracker tr = access.tracker();
				changeTracker = tr.getChangeTracker(level);
				counter = countCache.get(level, changeTracker, access, tr, getFilter(), count, lessThan, analog);
			} finally {
				NetworkDoctor.end(stats, level.getGameTime(), t0);
			}
			if(analog) {
				currSignal = RedstoneSignals.emitterSignal(counter, count, lessThan);
			} else if(lessThan ? counter < count : counter > count) {
				currSignal = RedstoneSignals.MAX;
			}
		} else countCache.invalidate();
		if(currSignal != signal) {
			if (lastStateChangeTick == Long.MIN_VALUE || level.getGameTime() - lastStateChangeTick >= HYSTERESIS_TICKS) {
				lastStateChangeTick = level.getGameTime();
				level.setBlock(worldPosition, state.setValue(LevelEmitterBlock.POWER, currSignal).setValue(LevelEmitterBlock.POWERED, currSignal > 0), 3);

				Direction direction = state.getValue(LevelEmitterBlock.FACING);
				BlockPos blockpos = worldPosition.relative(direction);
				if (Platform.notifyBlocks(level, worldPosition, direction)) {
					level.neighborChanged(blockpos, state.getBlock(), null);
					level.updateNeighborsAtExceptFromFacing(blockpos, state.getBlock(), direction.getOpposite(), null);
				}
			}
		}
	}

	@Override
	public void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		StoredItemStack f = getFilter();
		if (f != null) {
			ItemStack is = f.getStack();
			if (!is.isEmpty())
				output.store("Filter", ItemStack.CODEC, is);
		}
		output.putInt("Count", count);
		output.putBoolean("lessThan", lessThan);
		output.putBoolean("analog", analog);
	}

	@Override
	public void loadAdditional(ValueInput input) {
		CompoundTag nbtIn = ValueTags.read(input);
		HolderLookup.Provider provider = input.lookup();
		super.loadAdditional(input);
		// LegacyData: an emitter saved by the 1.20.1 builds holds a 1.20.1 item stack
		setFilter(LegacyData.parseItemStack(provider, nbtIn.getCompoundOrEmpty("Filter")));
		count = nbtIn.getIntOr("Count", 0);
		lessThan = nbtIn.getBooleanOr("lessThan", false);
		analog = nbtIn.getBooleanOr("analog", false);
	}

	public void setFilter(ItemStack filter) {
		this.filter = filter.isEmpty() ? null : new StoredItemStack(filter);
		changeTracker = Long.MIN_VALUE;
		setChanged();
	}

	public StoredItemStack getFilter() {
		return filter;
	}

	public void setCount(int count) {
		this.count = Math.max(0, count);
		changeTracker = Long.MIN_VALUE;
		setChanged();
	}

	public int getCount() {
		return count;
	}

	public void setLessThan(boolean lessThan) {
		this.lessThan = lessThan;
		changeTracker = Long.MIN_VALUE;
		setChanged();
	}

	public boolean isLessThan() {
		return lessThan;
	}

	/** Analog mode: the signal strength follows the stored amount, instead of 15 while the condition holds. */
	public void setAnalog(boolean analog) {
		this.analog = analog;
		changeTracker = Long.MIN_VALUE;
		setChanged();
	}

	public boolean isAnalog() {
		return analog;
	}

	@Override
	public AbstractContainerMenu createMenu(int p_createMenu_1_, Inventory p_createMenu_2_, Player p_createMenu_3_) {
		return new LevelEmitterMenu(p_createMenu_1_, p_createMenu_2_, this);
	}

	@Override
	public Component getDisplayName() {
		return Component.translatable("menu.simple_storage_remastered.level_emitter");
	}

	public boolean stillValid(Player p_59619_) {
		if (this.level.getBlockEntity(this.worldPosition) != this) {
			return false;
		} else {
			return !(p_59619_.distanceToSqr(this.worldPosition.getX() + 0.5D, this.worldPosition.getY() + 0.5D, this.worldPosition.getZ() + 0.5D) > 64.0D);
		}
	}

	@Override
	public void onLoad() {
		super.onLoad();
		if (!level.isClientSide() && !isRemoved()) {
			countCache.invalidate();// loaded or reloaded: always count again
			BlockState state = level.getBlockState(worldPosition);
			Direction facing = state.getValue(BlockStateProperties.FACING);
			cachedFacing = facing;
			topCache.onLoad(level, worldPosition.relative(facing.getOpposite()), facing, this);
			NetworkDoctor.track(this);
		}
	}

	@Override
	public boolean isOnNetwork(NetworkStats network) {
		if (network == null || level == null || cachedFacing == null)return false;
		return NetworkDoctor.statsOf(topCache.getAccess(level, worldPosition.relative(cachedFacing.getOpposite()))) == network;
	}
}
