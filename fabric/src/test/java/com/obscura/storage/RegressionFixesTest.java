package com.obscura.storage;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.CombinedStorage;
import net.minecraft.world.Container;
import com.obscura.storage.block.entity.IInventoryConnector;
import com.obscura.storage.fabric.inventory.FabricBlockInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IProxy;
import com.obscura.storage.inventory.MultiInventoryAccess;

/** Only the helpers the engine tests need; the tests of this class are not ported yet. */
class RegressionFixesTest {
	/** A block inventory access whose block can be swapped out, like a chest being replaced. */
	static final class SwappableAccess extends FabricBlockInventoryAccess {
		Container container;

		SwappableAccess(Container container) {
			this.container = container;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Storage<ItemVariant> get() {
			if (container == null)return null;
			return (Storage<ItemVariant>) (Storage<?>) InventoryStorage.of(container, null);
		}

		@Override
		public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
			return this;
		}
	}

	/** A connector exposing a fixed list of inventories, with no further linked connectors. */
	static final class FakeConnector implements IInventoryConnector {
		private final List<IInventoryAccess> inventories;

		FakeConnector(List<IInventoryAccess> inventories) {
			this.inventories = inventories;
		}

		@Override
		public IInventoryAccess getMergedHandler() {
			return null;
		}

		@Override
		public Collection<IInventoryAccess> getConnectedInventories() {
			return inventories;
		}

		@Override
		public Collection<IInventoryConnector> getConnectedConnectors() {
			return List.of();
		}

		@Override
		public boolean hasConnectedInventories() {
			return !inventories.isEmpty();
		}
	}

	/** Minimal concrete MultiInventoryAccess, see DoubleChestTrackerTest.TestMulti for the lazy self. */
	static final class Multi extends MultiInventoryAccess {
		private Storage<ItemVariant> self;

		void rebuild(List<IInventoryAccess> invs) {
			build(new FakeConnector(invs), List.of());
		}

		@Override
		public Storage<ItemVariant> get() {
			if (self == null) self = new CombinedStorage<>(List.<Storage<ItemVariant>>of());
			return self;
		}
	}
}
