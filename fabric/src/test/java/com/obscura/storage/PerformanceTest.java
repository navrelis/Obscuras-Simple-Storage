package com.obscura.storage;

import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.Direction;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IProxy;
import com.obscura.storage.fabric.inventory.FabricBlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.inventory.filter.ItemPredicate;
import com.obscura.storage.util.Priority;

/** Only the helpers the engine tests need; the tests of this class are not ported yet. */
class PerformanceTest {
	/** A filter whose answer and keep-last can be switched, and that reports it through stateVersion. */
	static final class SwitchableFilter implements IFilter, ItemPredicate {
		Item allowed;
		boolean keepLast;
		long version = ItemPredicate.nextStateVersion();

		SwitchableFilter(Item allowed) {
			this.allowed = allowed;
		}

		void allow(Item item) {
			allowed = item;
			version = ItemPredicate.nextStateVersion();
		}

		@Override
		public boolean test(StoredItemStack stack) {
			return stack.getStack().is(allowed);
		}

		@Override
		public long stateVersion() {
			return version;
		}

		@Override
		public ItemPredicate getItemPred() {
			return this;
		}

		@Override
		public boolean isKeepLast() {
			return keepLast;
		}

		@Override
		public Priority getPriority() {
			return Priority.NORMAL;
		}
	}

	/** Brewing stand shape: top = ingredient, bottom = bottles + ingredient, sides = bottles + fuel. */
	static final class BrewingLike extends SimpleContainer implements WorldlyContainer {
		BrewingLike() {
			super(5);
		}

		@Override
		public int[] getSlotsForFace(Direction side) {
			return switch (side) {
			case UP -> new int[] {3};
			case DOWN -> new int[] {0, 1, 2, 3};
			default -> new int[] {0, 1, 2, 4};
			};
		}

		@Override
		public boolean canPlaceItemThroughFace(int index, ItemStack stack, Direction dir) {
			return true;
		}

		@Override
		public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction dir) {
			// Like vanilla side rules differing per face: slot 0 can only be taken out from below
			return index != 0 || dir == Direction.DOWN;
		}
	}

	static final class FaceAccess extends FabricBlockInventoryAccess {
		private final WorldlyContainer container;
		private final Direction side;

		FaceAccess(WorldlyContainer container, Direction side) {
			this.container = container;
			this.side = side;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Storage<ItemVariant> get() {
			return (Storage<ItemVariant>) (Storage<?>) InventoryStorage.of(container, side);
		}

		// The production versions read a BlockApiCache, which these test accesses do not have
		@Override
		public int getSlotCount() {
			int c = 0;
			for (var ignored : get())c++;
			return c;
		}

		@Override
		public int getFreeSlotCount() {
			int c = 0;
			for (var s : get()) {
				if (s.isResourceBlank())c++;
			}
			return c;
		}

		@Override
		public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
			return this;
		}
	}
}
