package com.obscura.storage.forge.inventory;

import java.lang.ref.WeakReference;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.EmptyHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

import com.obscura.storage.inventory.IChangeTrackerAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.util.DoubleChests;
import com.obscura.storage.util.IValidInfo;

public class ForgeBlockInventoryAccess extends BlockInventoryAccess implements ForgeInventoryAccess {
	private boolean valid;
	/** The block this access belongs to. Once it is gone nobody is told about changes here any more, see {@link #get}. */
	private IValidInfo owner;
	private Lookup itemCache;
	private IInventoryChangeTracker.Delegate tracker = new IInventoryChangeTracker.Delegate();
	/**
	 * The one tracker this access owns, for handlers that do not carry their own. Owned per access
	 * (per block face) rather than looked up by handler identity, like the Fabric twin: the
	 * accumulated slot state belongs to the face, and a re-created capability (a chest that became
	 * a double chest, a replaced block) is diffed against it instead of starting from nothing.
	 */
	private ForgeInventoryChangeTracker ownTracker;

	// Slot counts are asked for several times per tick (usage info, terminals): cache per game tick.
	private int cachedSlotCount = -1;
	private int cachedFreeSlotCount = -1;
	private long slotCountCheckTime = Long.MIN_VALUE;

	private final Runnable onInvalid;

	public ForgeBlockInventoryAccess() {
		this(() -> {});
	}

	/** @param onInvalid called when the block reports that its handler may have changed */
	public ForgeBlockInventoryAccess(Runnable onInvalid) {
		this.onInvalid = onInvalid;
	}

	@Override
	public void onLoad(Level level, BlockPos worldPosition, Direction side, IValidInfo isValid) {
		valid = true;
		owner = isValid;
		itemCache = new Lookup((ServerLevel) level, worldPosition.immutable(), side);
	}

	/** False once the owner is gone: the access stays invalid until the next {@link #onLoad}. */
	private boolean keepListening() {
		if (valid && !owner.isObjectValid())valid = false;
		return valid;
	}

	@Override
	public IInventoryChangeTracker tracker() {
		IItemHandler itemHandler = get();
		if (itemHandler == null) {
			tracker.setDelegate(ForgeInventoryChangeTracker.NULL);
		} else if (itemHandler instanceof IChangeTrackerAccess a) {
			// Handlers that carry their own tracker keep using it.
			tracker.setDelegate(a.tracker());
		} else {
			if (ownTracker == null)ownTracker = new ForgeInventoryChangeTracker(itemHandler) {

				@Override
				protected void followAccess() {
					refresh(ForgeBlockInventoryAccess.this.get(), ForgeBlockInventoryAccess.this.face());
				}
			};
			ownTracker.refresh(itemHandler, face());
			tracker.setDelegate(ownTracker);
		}
		return tracker;
	}

	private IItemHandler faceHandler;
	private ForgeMultiInventoryAccess.Face face;

	/**
	 * The container and face behind this access's handler when it is a sided wrapper (a furnace
	 * seen from one side), else null. Looked up once per handler: a capability is re-created when
	 * the block changes, and the handler object changes with it.
	 */
	ForgeMultiInventoryAccess.Face face() {
		IItemHandler h = get();
		if (h == null)return null;
		if (h != faceHandler) {
			face = ForgeMultiInventoryAccess.faceOf(h, getLevel(), getPos(), getSide());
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
		if (chunk == null) {
			c.forget();
			return null;
		}
		BlockPos other = otherHalfPos(c.pos(), chunk.getBlockState(c.pos()));
		if (other != null && fullChunk(c.level(), other) == null)return null;
		IItemHandler h = c.getCapability(chunk);
		if (!holdsRemovedHalf(h, c.level(), other))return h;
		// Forge only drops a chest's handler when its own block state changes, not when the other half is replaced
		BlockEntity be = chunk.getBlockEntity(c.pos(), LevelChunk.EntityCreationType.IMMEDIATE);
		be.invalidateCaps();
		be.reviveCaps();
		c.forget();
		h = c.getCapability(chunk);
		return holdsRemovedHalf(h, c.level(), other) ? null : h;
	}

	/** Whether {@code h} is a double chest's handler whose other half is no longer the block entity at {@code other}. */
	private static boolean holdsRemovedHalf(IItemHandler h, ServerLevel level, BlockPos other) {
		if (other == null || !(h instanceof InvWrapper w) || !(w.getInv() instanceof CompoundContainer cc))return false;
		BlockEntity half = fullChunk(level, other).getBlockEntity(other, LevelChunk.EntityCreationType.IMMEDIATE);
		return half instanceof Container c && !cc.contains(c);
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

	/**
	 * The item handler of a block: the block entity's capability seen from {@code side}, otherwise a vanilla container
	 * there (composter, minecart chest). Null when there is neither.
	 */
	public static IItemHandler find(Level level, BlockPos pos, Direction side) {
		BlockEntity be = level.getBlockEntity(pos);
		if (be != null) {
			IItemHandler h = be.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
			if (h != null)return h;
		}
		return containerAt(level, pos, side);
	}

	static IItemHandler containerAt(Level level, BlockPos pos, Direction side) {
		Container c = HopperBlockEntity.getContainerAt(level, pos);
		if (c == null)return null;
		if (c instanceof WorldlyContainer w && side != null)return new SidedInvWrapper(w, side);
		return new InvWrapper(c);
	}

	/**
	 * One block face's capability, kept until Forge invalidates it (block removed or changed, chunk unloaded). A
	 * container without a capability is looked up on every call, nothing reports its changes.
	 */
	private final class Lookup {
		private final ServerLevel level;
		private final BlockPos pos;
		private final Direction side;
		private LazyOptional<IItemHandler> lazy = LazyOptional.empty();
		private BlockEntity blockEntity;
		private IItemHandler live;

		private Lookup(ServerLevel level, BlockPos pos, Direction side) {
			this.level = level;
			this.pos = pos;
			this.side = side;
		}

		ServerLevel level() {
			return level;
		}

		BlockPos pos() {
			return pos;
		}

		Direction context() {
			return side;
		}

		void forget() {
			lazy = LazyOptional.empty();
			blockEntity = null;
		}

		IItemHandler getCapability(LevelChunk chunk) {
			BlockEntity be = chunk.getBlockEntity(pos, LevelChunk.EntityCreationType.IMMEDIATE);
			if (be != blockEntity || !lazy.isPresent()) {
				blockEntity = be;
				lazy = be != null ? be.getCapability(ForgeCapabilities.ITEM_HANDLER, side) : LazyOptional.empty();
				if (lazy.isPresent())listen(lazy, new WeakReference<>(this));
			}
			IItemHandler h = lazy.orElse(null);
			if (h != null)return h;
			IItemHandler vanilla = containerAt(level, pos, side);
			if (vanilla == null || be != null)return vanilla;
			if (live == null)live = new LiveContainer(level, pos, side);
			return live;
		}

		private void invalidated(LazyOptional<IItemHandler> which) {
			if (which != lazy)return;
			forget();
			if (keepListening())onInvalid.run();
		}
	}

	/** A listener can't be removed again, so it must not keep the access alive. */
	private static void listen(LazyOptional<IItemHandler> lazy, WeakReference<ForgeBlockInventoryAccess.Lookup> ref) {
		lazy.addListener(l -> {
			ForgeBlockInventoryAccess.Lookup lookup = ref.get();
			if (lookup != null)lookup.invalidated(l);
		});
	}

	@Override
	public void markInvalid() {
		valid = false;
		// Drop the accumulated slot state with the access: this face is no longer part of the
		// network, and a later reuse must not diff against a removed block's contents.
		ownTracker = null;
	}

	@Override
	public BlockPos getPos() {
		var c = itemCache;
		return c != null ? c.pos() : null;
	}

	@Override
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
	public String toString() {
		var c = itemCache;
		return "BlockInventoryAccess at " + (c != null ? c.pos() : "<unbound>");
	}
}
