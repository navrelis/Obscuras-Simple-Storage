package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.SharedConstants;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.obscura.storage.DoubleChestTrackerTest.DoubleChestAccess;
import com.obscura.storage.DoubleChestTrackerTest.SidedBlockAccess;
import com.obscura.storage.DoubleChestTrackerTest.SidedTestContainer;
import com.obscura.storage.DoubleChestTrackerTest.TickClock;
import com.obscura.storage.PerformanceTest.BrewingLike;
import com.obscura.storage.PerformanceTest.FaceAccess;
import com.obscura.storage.PerformanceTest.SwitchableFilter;
import com.obscura.storage.RegressionFixesTest.Multi;
import com.obscura.storage.RegressionFixesTest.SwappableAccess;
import com.obscura.storage.fabric.inventory.FabricFilteredInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.IInventoryAccess.IMultiThreadedTracker;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.WorldStates;

/**
 * The off-thread change scan ({@code runMultithreaded = true}) must give exactly the results of the
 * main-thread scan, also now that it checks an unchanged inventory on the server thread instead of
 * copying its slots. Both run side by side on two identical sets of inventories that get the same
 * random changes, and every tick their reports and tracked stacks are compared.
 */
class OffThreadScanTest {
	static final Item[] ITEMS = {Items.STONE, Items.DIRT, Items.DIAMOND, Items.EMERALD};
	private static final List<StoredItemStack> KEYS = new ArrayList<>();
	private static final int SEEDS = 5, TICKS = 1500;

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		for (Item it : ITEMS) {
			KEYS.add(new StoredItemStack(new ItemStack(it), 1));
			for (int n = 0; n < 2; n++)KEYS.add(new StoredItemStack(named(new ItemStack(it), n), 1));
		}
	}

	private static ItemStack named(ItemStack s, int n) {
		s.setHoverName(Component.literal("n" + n));
		return s;
	}

	/** One set of inventories with every member shape a network has: plain, double, sided, two faces, filtered. */
	static final class World {
		final List<SimpleContainer> containers = new ArrayList<>();
		final List<SwappableAccess> swappable = new ArrayList<>();
		final List<Container> original = new ArrayList<>();
		final SimpleContainer spare = new SimpleContainer(9);
		final SwitchableFilter filter = new SwitchableFilter(Items.STONE);
		final List<IInventoryAccess> members = new ArrayList<>();

		World() {
			for (int i = 0; i < 8; i++) {
				SimpleContainer c = new SimpleContainer(9);
				containers.add(c);
				SwappableAccess a = new SwappableAccess(c);
				swappable.add(a);
				original.add(c);
				members.add(a);
			}
			SimpleContainer left = new SimpleContainer(27), right = new SimpleContainer(27);
			containers.add(left);
			containers.add(right);
			members.add(new DoubleChestAccess(left, right));
			SidedTestContainer furnace = new SidedTestContainer(3);
			containers.add(furnace);
			members.add(new SidedBlockAccess(furnace));
			BrewingLike stand = new BrewingLike();
			containers.add(stand);
			members.add(new FaceAccess(stand, Direction.DOWN));
			members.add(new FaceAccess(stand, Direction.NORTH));
			for (int i = 0; i < 2; i++) {
				SimpleContainer c = new SimpleContainer(9);
				containers.add(c);
				members.add(new FabricFilteredInventoryAccess(new SwappableAccess(c), filter));
			}
			containers.add(spare);
		}
	}

	static ItemStack randomStack(Random r) {
		ItemStack s = new ItemStack(ITEMS[r.nextInt(ITEMS.length)], 1 + r.nextInt(64));
		if (r.nextInt(4) == 0)named(s, r.nextInt(2));
		return s;
	}

	/** Random changes; two worlds get the same ones from two Randoms with the same seed. */
	static void mutate(World w, Random r) {
		if (r.nextInt(2) == 0)return;// idle tick
		int ops = 1 + r.nextInt(3);
		for (int k = 0; k < ops; k++) {
			SimpleContainer c = w.containers.get(r.nextInt(w.containers.size()));
			int slot = r.nextInt(c.getContainerSize());
			switch (r.nextInt(8)) {
			case 0, 1 -> c.setItem(slot, randomStack(r));
			case 2 -> c.setItem(slot, ItemStack.EMPTY);
			case 3 -> {
				// changed in place, like vanilla code does
				int n = 1 + r.nextInt(64);
				if (!c.getItem(slot).isEmpty())c.getItem(slot).setCount(n);
			}
			case 4 -> {
				// changed and changed back before the next scan
				ItemStack old = c.getItem(slot).copy();
				c.setItem(slot, randomStack(r));
				c.setItem(slot, old);
			}
			case 5 -> w.filter.allow(ITEMS[r.nextInt(ITEMS.length)]);// filter change without an item change
			case 6 -> w.filter.keepLast = !w.filter.keepLast;
			default -> {
				// block replaced (by another inventory or by nothing) and back
				int i = r.nextInt(w.swappable.size());
				SwappableAccess a = w.swappable.get(i);
				boolean toSpare = r.nextBoolean();
				a.container = a.container != w.original.get(i) ? w.original.get(i) : toSpare ? w.spare : null;
			}
			}
		}
	}

	private static List<String> contents(IInventoryChangeTracker tr, boolean parallel) {
		return tr.streamWrappedStacks(parallel)
				.map(s -> BuiltInRegistries.ITEM.getKey(s.getStack().getItem()) + " " + s.getStack().getTag() + " x" + s.getQuantity())
				.sorted().toList();
	}

	private static void assertSame(IInventoryChangeTracker a, IInventoryChangeTracker b, String where) {
		assertEquals(contents(a, false), contents(b, false), where + ": tracked stacks");
		for (StoredItemStack key : KEYS)assertEquals(a.countItems(key), b.countItems(key), where + ": count of " + key.getStack());
	}

	/** What MultiInventoryAccess does for one member with runMultithreaded = true. */
	@SuppressWarnings("unchecked")
	private static long offThreadPoll(IInventoryChangeTracker tr, Level level, int[] images) {
		IMultiThreadedTracker<Object, Object> mt = (IMultiThreadedTracker<Object, Object>) tr;
		Object prep = mt.prepForOffThread(level);
		if (prep == null)return tr.getChangeTracker(level);
		images[0]++;
		return mt.finishOffThreadProcess(level, mt.processOffThread(prep));
	}

	@Test
	@DisplayName("S1: each member's off-thread scan reports what the main-thread scan reports, over random changes")
	void memberScansMatch() {
		for (long seed = 1; seed <= SEEDS; seed++) {
			WorldStates.clearWorldStates();
			TickClock clock = new TickClock();
			Level level = DoubleChestTrackerTest.fakeLevel(clock);
			World main = new World(), off = new World();
			Random rm = new Random(seed), ro = new Random(seed);
			int n = main.members.size();
			long[] lastMain = new long[n], lastOff = new long[n];
			int[] images = {0};
			int polls = 0;
			for (int t = 0; t < TICKS; t++) {
				mutate(main, rm);
				mutate(off, ro);
				clock.tick();
				for (int i = 0; i < n; i++) {
					IInventoryChangeTracker tm = main.members.get(i).tracker();
					IInventoryChangeTracker to = off.members.get(i).tracker();
					long vm = tm.getChangeTracker(level);
					long vo = offThreadPoll(to, level, images);
					polls++;
					String where = "seed " + seed + " tick " + t + " member " + i;
					assertEquals(vm != lastMain[i], vo != lastOff[i], where + ": change reported");
					lastMain[i] = vm;
					lastOff[i] = vo;
					assertSame(tm, to, where);
				}
			}
			assertTrue(images[0] < polls / 2, "unchanged members take no slot copy (" + images[0] + " copies in " + polls + " polls)");
		}
	}

	@Test
	@DisplayName("S1: a network gives the same results with runMultithreaded true and false, over random changes")
	void networkResultsMatchForBothSettings() {
		boolean saved = MultiInventoryAccess.runMultithreaded;
		try {
			for (long seed = 1; seed <= SEEDS; seed++) {
				WorldStates.clearWorldStates();
				TickClock clock = new TickClock();
				Level level = DoubleChestTrackerTest.fakeLevel(clock);
				World ws = new World(), wm = new World();
				Multi single = new Multi(), multi = new Multi();
				single.rebuild(new ArrayList<>(ws.members));
				multi.rebuild(new ArrayList<>(wm.members));
				assertTrue(multi.getConnected().size() > 8, "more than 8 members: the parallel stream is used");
				Random rs = new Random(seed), rm = new Random(seed);
				long lastS = 0, lastM = 0;
				for (int t = 0; t < TICKS; t++) {
					String where = "seed " + seed + " tick " + t;
					mutate(ws, rs);
					mutate(wm, rm);
					// moves through the network between scans (they also report the slot to its tracker)
					assertEquals(move(single, rs), move(multi, rm), where + ": moved items");
					clock.tick();
					MultiInventoryAccess.runMultithreaded = false;
					long vs = single.tracker().getChangeTracker(level);
					MultiInventoryAccess.runMultithreaded = true;
					long vm = multi.tracker().getChangeTracker(level);
					assertEquals(vs != lastS, vm != lastM, where + ": change reported");
					lastS = vs;
					lastM = vm;
					assertSame(single.tracker(), multi.tracker(), where);
					assertEquals(contents(single.tracker(), true), contents(multi.tracker(), true), where + ": parallel stream");
				}
			}
		} finally {
			MultiInventoryAccess.runMultithreaded = saved;
		}
	}

	/** Sometimes pulls from or pushes into the network; returns what moved. */
	static String move(Multi net, Random r) {
		switch (r.nextInt(6)) {
		case 0:
			ItemStack want = new ItemStack(ITEMS[r.nextInt(ITEMS.length)]);
			int max = 1 + r.nextInt(80);
			return "pulled " + net.pullMatchingStack(want, max).getCount();
		case 1:
			return "left " + net.pushStack(randomStack(r)).getCount();
		default:
			return "";
		}
	}
}
