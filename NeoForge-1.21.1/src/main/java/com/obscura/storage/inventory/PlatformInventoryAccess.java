package com.obscura.storage.inventory;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

import com.obscura.storage.block.entity.BlockFilterAttachment;
import com.obscura.storage.platform.Platform;
import com.obscura.storage.util.IValidInfo;

public interface PlatformInventoryAccess extends IInventoryAccess {
	public static final PlatformInventoryAccess EMPTY = new PlatformInventoryAccess() {

		@Override
		public IInventoryChangeTracker tracker() {
			return InventoryChangeTracker.NULL;
		}

		@Deprecated
		@Override
		public IItemHandler get() {
			return EmptyItemHandler.INSTANCE;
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
		private boolean valid;
		/** The block this access belongs to. Once it is gone nobody is told about changes here any more, see {@link #get}. */
		private IValidInfo owner;
		private BlockCapabilityCache<IItemHandler, Direction> itemCache;
		private IInventoryChangeTracker.Delegate tracker = new IInventoryChangeTracker.Delegate();
		/**
		 * The one tracker this access owns, for handlers that do not carry their own. Owned per access
		 * (per block face) rather than looked up by handler identity, like the Fabric twin: the
		 * accumulated slot state belongs to the face, and a re-created capability (a chest that became
		 * a double chest, a replaced block) is diffed against it instead of starting from nothing.
		 */
		private InventoryChangeTracker ownTracker;

		// Slot counts are asked for several times per tick (usage info, terminals): cache per game tick.
		private int cachedSlotCount = -1;
		private int cachedFreeSlotCount = -1;
		private long slotCountCheckTime = Long.MIN_VALUE;

		public void onLoad(Level level, BlockPos worldPosition, Direction side, IValidInfo isValid) {
			valid = true;
			owner = isValid;
			itemCache = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, (ServerLevel) level, worldPosition, side, this::keepListening, this::onInvalid);
		}

		/** Answering false ends the cache's listener for good: the access stays invalid until the next {@link #onLoad}. */
		private boolean keepListening() {
			if (valid && !owner.isObjectValid())valid = false;
			return valid;
		}

		protected void onInvalid() {
		}

		@Override
		public IInventoryChangeTracker tracker() {
			IItemHandler itemHandler = get();
			if (itemHandler == null) {
				tracker.setDelegate(InventoryChangeTracker.NULL);
			} else if (itemHandler instanceof IChangeTrackerAccess a) {
				// Handlers that carry their own tracker keep using it.
				tracker.setDelegate(a.tracker());
			} else {
				if (ownTracker == null)ownTracker = new InventoryChangeTracker(itemHandler) {

					@Override
					protected void followAccess() {
						refresh(BlockInventoryAccess.this.get(), BlockInventoryAccess.this.face());
					}
				};
				ownTracker.refresh(itemHandler, face());
				tracker.setDelegate(ownTracker);
			}
			return tracker;
		}

		private IItemHandler faceHandler;
		private PlatformMultiInventoryAccess.Face face;

		/**
		 * The container and face behind this access's handler when it is a sided wrapper (a furnace
		 * seen from one side), else null. Looked up once per handler: a capability is re-created when
		 * the block changes, and the handler object changes with it.
		 */
		PlatformMultiInventoryAccess.Face face() {
			IItemHandler h = get();
			if (h == null)return null;
			if (h != faceHandler) {
				face = PlatformMultiInventoryAccess.faceOf(h, getLevel(), getPos(), getSide());
				faceHandler = h;
			}
			return face;
		}

		/**
		 * The handler, or null when there is none. Also null once the owner was removed: another network can keep this
		 * access for a few ticks (linked connectors), but the cache would throw after the next invalidation, or look the
		 * handler up without a listener and keep it after its block is gone. Also null while its chunk, or the chunk
		 * of the other half of a double chest, is not completely loaded. That is checked before the cache is asked: the
		 * lookup could load the other half's chunk, or the cache would keep "nothing there" after the chunk came back.
		 */
		@Deprecated
		@Override
		public IItemHandler get() {
			var c = itemCache;
			if (c == null || !valid || !owner.isObjectValid())return null;
			LevelChunk chunk = fullChunk(c.level(), c.pos());
			if (chunk == null)return null;
			BlockPos other = otherHalfPos(c.pos(), chunk.getBlockState(c.pos()));
			if (other != null && fullChunk(c.level(), other) == null)return null;
			IItemHandler h = c.getCapability();
			BlockEntity gone = removedHalf(h);
			if (gone == null)return h;
			// The cache only watches this half. Never load the other half's chunk for the new lookup.
			BlockPos p = gone.getBlockPos();
			if (c.level().getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4) == null)return null;
			c.level().invalidateCapabilities(c.pos());
			h = c.getCapability();
			return removedHalf(h) == null ? h : null;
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

		/** The removed half of the double chest behind {@code h}; null when both are there, or for anything else. */
		private static BlockEntity removedHalf(IItemHandler h) {
			if (!(h instanceof InvWrapper w) || !(w.getInv() instanceof CompoundContainer cc))return null;
			BlockEntity gone = removed(cc.container1);
			return gone != null ? gone : removed(cc.container2);
		}

		private static BlockEntity removed(Container half) {
			return half instanceof BlockEntity be && be.isRemoved() ? be : null;
		}

		public static boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction direction) {
			return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, state, null, direction) != null;
		}

		@Override
		public void markInvalid() {
			valid = false;
			// Drop the accumulated slot state with the access: this face is no longer part of the
			// network, and a later reuse must not diff against a removed block's contents.
			ownTracker = null;
		}

		public boolean exists() {
			return get() != null;
		}

		/** The block this access reads from, or null when it is not bound to one. */
		public BlockPos getPos() {
			var c = itemCache;
			return c != null ? c.pos() : null;
		}

		/** The level of {@link #getPos()}, or null when this access is not bound to a block. */
		public Level getLevel() {
			var c = itemCache;
			return c != null ? c.level() : null;
		}

		/** The side of the block this access reads from, or null when it is not bound to one. */
		public Direction getSide() {
			var c = itemCache;
			return c != null ? c.context() : null;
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
			var c = itemCache;
			long time = c != null ? c.level().getGameTime() : -1;
			if (slotCountCheckTime != time) {
				IItemHandler h = get();
				if (h == null) {
					cachedSlotCount = 0;
					cachedFreeSlotCount = 0;
				} else {
					int cnt = h.getSlots(), em = 0;
					for (int i = 0; i < cnt; i++) {
						if (h.getStackInSlot(i).isEmpty())em++;
					}
					cachedSlotCount = cnt;
					cachedFreeSlotCount = em;
				}
				slotCountCheckTime = time;
			}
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

		@Override
		public String toString() {
			var c = itemCache;
			return "BlockInventoryAccess at " + (c != null ? c.pos() : "<unbound>");
		}
	}

	@Deprecated
	@Override
	IItemHandler get();

	@Override
	public default int getFreeSlotCount() {
		IItemHandler itemHandler = get();
		if (itemHandler == null)return 0;
		int empty = 0;
		for(int i = 0;i<itemHandler.getSlots();i++) {
			if(itemHandler.getStackInSlot(i).isEmpty())empty++;
		}
		return empty;
	}

	@Override
	public default int getSlotCount() {
		IItemHandler itemHandler = get();
		if (itemHandler == null)return 0;
		return itemHandler.getSlots();
	}

	public static BlockFilter getBlockFilterAt(Level level, BlockPos p, boolean make) {
		return getBlockFilter(level.getBlockEntity(p), make);
	}

	public static BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		if (be == null || (!make && !be.hasData(Platform.BLOCK_FILTER)))return null;
		return be.getData(Platform.BLOCK_FILTER).getFilter();
	}

	public static void removeBlockFilterAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be == null || !be.hasData(Platform.BLOCK_FILTER))return;
		BlockFilterAttachment f = be.getData(Platform.BLOCK_FILTER);
		f.getFilter().dropContents(level, pos);
		be.removeData(Platform.BLOCK_FILTER);
		be.setChanged();
		BlockFilter.bumpConfigEpoch();
	}
}
