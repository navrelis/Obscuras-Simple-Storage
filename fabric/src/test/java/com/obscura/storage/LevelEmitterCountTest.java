package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.obscura.storage.DoubleChestTrackerTest.TickClock;
import com.obscura.storage.OffThreadScanTest.World;
import com.obscura.storage.RegressionFixesTest.Multi;
import com.obscura.storage.RegressionFixesTest.SwappableAccess;
import com.obscura.storage.block.entity.LevelEmitterBlockEntity.CountCache;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.InventorySlot;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.ItemPredicate;
import com.obscura.storage.util.WorldStates;

/**
 * The level emitter reuses its last count only while nothing it depends on changed, and then gives
 * exactly what a fresh count gives.
 */
class LevelEmitterCountTest {
	private static final int TICKS = 1500;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	/** Passes a real tracker through and counts how often it is streamed. */
	static final class Counting extends FakeTracker {
		final IInventoryChangeTracker inner;

		Counting(IInventoryChangeTracker inner) {
			this.inner = inner;
		}

		@Override
		public long getChangeTracker(Level level) {
			return inner.getChangeTracker(level);
		}

		@Override
		public boolean unchangedSinceScan(Level level) {
			return inner.unchangedSinceScan(level);
		}

		@Override
		public Stream<StoredItemStack> streamWrappedStacks(boolean parallel) {
			streams++;
			return inner.streamWrappedStacks(parallel);
		}
	}

	/** A tracker with a settable value and stacks that counts how often it is streamed. */
	static class FakeTracker implements IInventoryChangeTracker {
		long value = 1;
		boolean unchanged = true;
		List<StoredItemStack> stacks = new ArrayList<>();
		int streams;

		@Override
		public long getChangeTracker(Level level) {
			return value;
		}

		@Override
		public boolean unchangedSinceScan(Level level) {
			return unchanged;
		}

		@Override
		public Stream<StoredItemStack> streamWrappedStacks(boolean parallel) {
			streams++;
			return stacks.stream();
		}

		@Override
		public long countItems(StoredItemStack filter) {
			throw new UnsupportedOperationException();
		}

		@Override
		public InventorySlot findSlot(ItemPredicate filter, boolean findEmpty) {
			throw new UnsupportedOperationException();
		}

		@Override
		public InventorySlot findSlotAfter(InventorySlot slot, ItemPredicate filter, boolean findEmpty, boolean loop) {
			throw new UnsupportedOperationException();
		}

		@Override
		public InventorySlot findSlotDest(StoredItemStack forStack) {
			throw new UnsupportedOperationException();
		}

		@Override
		public InventorySlot findSlotDestAfter(InventorySlot slot, StoredItemStack forStack, boolean loop) {
			throw new UnsupportedOperationException();
		}
	}

	private static StoredItemStack key(ItemStack s) {
		return new StoredItemStack(s, 1);
	}

	@Test
	@DisplayName("S3: the count is reused only while tracker, filter, threshold, mode and connection are unchanged")
	void eachInputCountsAgain() {
		Level level = DoubleChestTrackerTest.fakeLevel(new TickClock());
		IInventoryAccess access = new SwappableAccess(new SimpleContainer(1)), other = new SwappableAccess(new SimpleContainer(1));
		FakeTracker tr = new FakeTracker();
		tr.stacks.add(new StoredItemStack(new ItemStack(Items.STONE), 10));
		tr.stacks.add(new StoredItemStack(new ItemStack(Items.DIRT), 7));
		tr.stacks.add(new StoredItemStack(new ItemStack(Items.STONE), 5));
		StoredItemStack filter = key(new ItemStack(Items.STONE));
		CountCache cc = new CountCache();

		assertEquals(15, cc.get(level, 1, access, tr, filter, 4, false, false));
		assertEquals(1, tr.streams, "a new block entity (also after a chunk reload) always counts");
		assertEquals(15, cc.get(level, 1, access, tr, filter, 4, false, false));
		assertEquals(1, tr.streams, "nothing changed: the last count is reused");

		tr.stacks.add(new StoredItemStack(new ItemStack(Items.STONE), 1));
		tr.value = 2;
		assertEquals(16, cc.get(level, 2, access, tr, filter, 4, false, false));
		assertEquals(2, tr.streams, "tracker moved");

		StoredItemStack sameItem = key(new ItemStack(Items.STONE));
		assertEquals(16, cc.get(level, 2, access, tr, sameItem, 4, false, false));
		assertEquals(3, tr.streams, "new filter item");
		assertEquals(7, cc.get(level, 2, access, tr, key(new ItemStack(Items.DIRT)), 4, false, false));
		assertEquals(4, tr.streams, "other filter item");
		StoredItemStack dirt = key(new ItemStack(Items.DIRT));
		cc.get(level, 2, access, tr, dirt, 4, false, false);
		cc.get(level, 2, access, tr, dirt, 5, false, false);
		assertEquals(6, tr.streams, "threshold");
		cc.get(level, 2, access, tr, dirt, 5, true, false);
		assertEquals(7, tr.streams, "less-than mode");
		cc.get(level, 2, access, tr, dirt, 5, true, true);
		assertEquals(8, tr.streams, "analog mode");
		cc.get(level, 2, other, tr, dirt, 5, true, true);
		assertEquals(9, tr.streams, "other access (reconnected to another network or block)");
		tr.unchanged = false;
		cc.get(level, 2, other, tr, dirt, 5, true, true);
		assertEquals(10, tr.streams, "a member changed after the network's scan");
		tr.unchanged = true;
		cc.get(level, 2, other, tr, dirt, 5, true, true);
		assertEquals(10, tr.streams);
		cc.invalidate();// onLoad (chunk reload), rotation, filter cleared
		assertEquals(7, cc.get(level, 2, other, tr, dirt, 5, true, true));
		assertEquals(11, tr.streams, "after invalidate");
	}

	@Test
	@DisplayName("S3: a block's tracker switching to another inventory with the same value counts again")
	void delegateTargetSwitchCountsAgain() {
		Level level = DoubleChestTrackerTest.fakeLevel(new TickClock());
		IInventoryAccess access = new SwappableAccess(new SimpleContainer(1));
		FakeTracker a = new FakeTracker(), b = new FakeTracker();
		a.stacks.add(new StoredItemStack(new ItemStack(Items.STONE), 3));
		b.stacks.add(new StoredItemStack(new ItemStack(Items.STONE), 9));
		IInventoryChangeTracker.Delegate d = new IInventoryChangeTracker.Delegate();
		d.setDelegate(a);
		StoredItemStack filter = key(new ItemStack(Items.STONE));
		CountCache cc = new CountCache();
		assertEquals(3, cc.get(level, 1, access, d, filter, 1, false, false));
		assertEquals(3, cc.get(level, 1, access, d, filter, 1, false, false));
		assertEquals(1, a.streams);
		d.setDelegate(b);// block replaced, same tracker value by chance
		assertEquals(9, cc.get(level, 1, access, d, filter, 1, false, false));
	}

	@Test
	@DisplayName("S3: a network notices a member that changed after its scan in the same tick")
	void networkSeesChangeAfterScan() {
		WorldStates.clearWorldStates();
		TickClock clock = new TickClock();
		Level level = DoubleChestTrackerTest.fakeLevel(clock);
		SimpleContainer c1 = new SimpleContainer(9), c2 = new SimpleContainer(9);
		c1.setItem(0, new ItemStack(Items.STONE, 10));
		c2.setItem(0, new ItemStack(Items.STONE, 20));
		Multi net = new Multi();
		net.rebuild(List.of(new SwappableAccess(c1), new SwappableAccess(c2)));
		clock.tick();
		net.tracker().getChangeTracker(level);
		// The first scan after the member list changed only records the members (no per-member compare), so it
		// never counts as unchanged: the emitter counts again, the safe side.
		assertFalse(net.tracker().unchangedSinceScan(level), "first scan after the members changed");
		clock.tick();
		net.tracker().getChangeTracker(level);
		assertTrue(net.tracker().unchangedSinceScan(level));
		assertEquals(3, net.pullMatchingStack(new ItemStack(Items.STONE), 3).getCount());
		assertFalse(net.tracker().unchangedSinceScan(level), "an item moved after the scan");
		clock.tick();
		net.tracker().getChangeTracker(level);
		assertTrue(net.tracker().unchangedSinceScan(level), "the next scan took it in");
		net.rebuild(List.of(new SwappableAccess(c1)));
		assertFalse(net.tracker().unchangedSinceScan(level), "members changed after the scan");
	}

	@Test
	@DisplayName("S3: over random changes the emitter's count always equals a fresh count, for both runMultithreaded values")
	void cachedCountEqualsFreshCount() {
		Config cfg = Config.get();
		boolean saved = cfg.runMultithreaded;
		try {
			for (boolean mt : new boolean[] {false, true}) {
				cfg.runMultithreaded = mt;
				for (long seed = 1; seed <= 5; seed++) {
					WorldStates.clearWorldStates();
					TickClock clock = new TickClock();
					Level level = DoubleChestTrackerTest.fakeLevel(clock);
					World w = new World();
					Multi net = new Multi();
					net.rebuild(new ArrayList<>(w.members));
					Random r = new Random(seed);
					CountCache cc = new CountCache();
					StoredItemStack filter = key(new ItemStack(Items.STONE));
					int count = 10;
					boolean lessThan = false, analog = false;
					IInventoryChangeTracker real = net.tracker();
					Counting tr = new Counting(real);
					for (int t = 0; t < TICKS; t++) {
						OffThreadScanTest.mutate(w, r);
						clock.tick();
						// another block of the network may scan first this tick, and items may move after that
						if (r.nextBoolean())net.tracker().getChangeTracker(level);
						OffThreadScanTest.move(net, r);
						switch (r.nextInt(20)) {
						case 0 -> filter = key(OffThreadScanTest.randomStack(r));
						case 1 -> count = r.nextInt(100);
						case 2 -> lessThan = !lessThan;
						case 3 -> analog = !analog;
						default -> {}
						}
						// What updateServer does, next to the count it did before (stream every time)
						long v = tr.getChangeTracker(level);
						StoredItemStack f = filter;
						long fresh = real.streamWrappedStacks(false).filter(f::equalItem).mapToLong(StoredItemStack::getQuantity).sum();
						assertEquals(fresh, cc.get(level, v, net, tr, f, count, lessThan, analog), "runMultithreaded " + mt + " seed " + seed + " tick " + t);
					}
					assertTrue(tr.streams > 0 && tr.streams < TICKS, "counted " + tr.streams + " times in " + TICKS + " ticks");
				}
			}
		} finally {
			cfg.runMultithreaded = saved;
		}
	}
}
