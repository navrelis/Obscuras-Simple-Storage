package com.obscura.storage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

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
import com.obscura.storage.RegressionFixesTest.Multi;
import com.obscura.storage.RegressionFixesTest.SwappableAccess;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.util.WorldStates;

/**
 * S-b: a network's change value with few members. Its per-member arrays never shrink below 8, so a network of one
 * inventory (or none) can be quiet; before, it reported a change on every scan.
 */
class NetworkTrackerCapacityTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	private static List<IInventoryAccess> chests(int n, List<SimpleContainer> out) {
		List<IInventoryAccess> l = new ArrayList<>();
		for (int i = 0; i < n; i++) {
			SimpleContainer c = new SimpleContainer(9);
			c.setItem(0, new ItemStack(Items.STONE, i + 1));
			out.add(c);
			l.add(new SwappableAccess(c));
		}
		return l;
	}

	/** Scans on two more ticks and checks that the second reports nothing new. */
	private static long settle(Multi net, TickClock clock, Level level, String what) {
		clock.tick();
		long v = net.tracker().getChangeTracker(level);
		clock.tick();
		assertEquals(v, net.tracker().getChangeTracker(level), what + ": no change, none reported");
		assertTrue(net.tracker().unchangedSinceScan(level), what + ": the scan is complete");
		return v;
	}

	@Test
	@DisplayName("S-b: one inventory without changes reports none, a real change is seen")
	void oneInventory() {
		WorldStates.clearWorldStates();
		TickClock clock = new TickClock();
		Level level = DoubleChestTrackerTest.fakeLevel(clock);
		List<SimpleContainer> cs = new ArrayList<>();
		Multi net = new Multi();
		net.rebuild(chests(1, cs));
		long v = settle(net, clock, level, "one inventory");
		for (int t = 0; t < 20; t++) {
			clock.tick();
			assertEquals(v, net.tracker().getChangeTracker(level), "quiet tick " + t);
		}
		cs.get(0).setItem(1, new ItemStack(Items.DIRT, 3));
		clock.tick();
		assertNotEquals(v, net.tracker().getChangeTracker(level), "a real change is seen");
		settle(net, clock, level, "after the change");
	}

	@Test
	@DisplayName("S-b: growing and shrinking the network, and an empty network")
	void growShrinkEmpty() {
		WorldStates.clearWorldStates();
		TickClock clock = new TickClock();
		Level level = DoubleChestTrackerTest.fakeLevel(clock);
		Multi net = new Multi();
		long last = settle(net, clock, level, "never built");
		int[] sizes = {1, 9, 40, 1, 0, 3, 0};
		for (int n : sizes) {
			List<SimpleContainer> cs = new ArrayList<>();
			net.rebuild(chests(n, cs));
			long v = settle(net, clock, level, n + " inventories");
			assertEquals(n, net.tracker().streamWrappedStacks(false).count(), n + " inventories: one stack each");
			if (n > 0) {
				cs.get(n - 1).setItem(2, new ItemStack(Items.DIRT));
				clock.tick();
				assertNotEquals(v, net.tracker().getChangeTracker(level), n + " inventories: a real change is seen");
				settle(net, clock, level, n + " inventories, after the change");
			}
			last = v;
		}
		assertTrue(last != Long.MIN_VALUE);
	}
}
