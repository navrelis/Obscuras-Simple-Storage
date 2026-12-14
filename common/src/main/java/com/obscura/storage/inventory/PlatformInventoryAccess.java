package com.obscura.storage.inventory;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.util.IValidInfo;

public interface PlatformInventoryAccess extends IInventoryAccess {
	public static final PlatformInventoryAccess EMPTY = new PlatformInventoryAccess() {

		@Override
		public IInventoryChangeTracker tracker() {
			return IStorageHelper.INSTANCE.emptyTracker();
		}

		@Deprecated
		@Override
		public Object get() {
			return IStorageHelper.INSTANCE.emptyHandler();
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
		public int getSlotCount() {
			return 0;
		}

		@Override
		public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
			return this;
		}
	};

	/** The inventory one face of a block exposes, made by {@code IStorageHelper.blockAccess}. */
	public static abstract class BlockInventoryAccess implements PlatformInventoryAccess {

		/** Binds this access to the block at {@code pos}. {@code owner} is the block that uses it. */
		public abstract void onLoad(Level level, BlockPos pos, Direction side, IValidInfo owner);

		/** The block this access reads from, or null when it is not bound to one. */
		public abstract BlockPos getPos();

		/** The level of {@link #getPos()}, or null when this access is not bound to a block. */
		public abstract Level getLevel();

		/**
		 * Makes the next {@link #get()} look the inventory up again instead of reusing the one found earlier this
		 * tick. Does nothing where no inventory is kept for the tick (NeoForge).
		 */
		public void invalidateTickCache() {}

		@SuppressWarnings("deprecation")
		public boolean exists() {
			return get() != null;
		}

		@SuppressWarnings("deprecation")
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

		public static boolean hasInventoryAt(Level level, BlockPos pos, BlockState state, Direction direction) {
			return IStorageHelper.INSTANCE.hasInventoryAt(level, pos, state, direction);
		}
	}

	public static BlockFilter getBlockFilterAt(Level level, BlockPos pos, boolean make) {
		return getBlockFilter(level.getBlockEntity(pos), make);
	}

	public static BlockFilter getBlockFilter(BlockEntity be, boolean make) {
		return IStorageHelper.INSTANCE.getBlockFilter(be, make);
	}

	public static void removeBlockFilterAt(Level level, BlockPos pos) {
		IStorageHelper.INSTANCE.removeBlockFilterAt(level, pos);
	}
}
