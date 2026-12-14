package com.obscura.storage.gametest;

import com.obscura.storage.inventory.*;
import com.obscura.storage.forge.inventory.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.IProxy;
import com.obscura.storage.inventory.PlatformInventoryAccess;

/**
 * Forge only: a network whose member leads back to the network itself (its own handler behind
 * another mod's wrapper, which this mod can't see through) must not make the slot table grow when
 * the network is built again with the same members.
 */
@GameTestNamespace(StorageMod.modid)
public class NetworkLoopGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;
	private static final int BUILDS = 10;

	/** Another mod's wrapper around a handler: not an IProxy, so the network can't tell it leads back. */
	/** setConnected is protected, and a test in the mod's package would split it between two Forge mods. */
	private static class Net extends ForgeMultiInventoryAccess {
		@Override
		public boolean setConnected(List<IInventoryAccess> connected) {
			return super.setConnected(connected);
		}
	}

	private record Wrapper(IItemHandler inner) implements IItemHandler {
		@Override
		public int getSlots() {
			return inner.getSlots();
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return inner.getStackInSlot(slot);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return inner.insertItem(slot, stack, simulate);
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return inner.extractItem(slot, amount, simulate);
		}

		@Override
		public int getSlotLimit(int slot) {
			return inner.getSlotLimit(slot);
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return inner.isItemValid(slot, stack);
		}
	}

	/** An access around a bare handler, like a block's, without a block. */
	private static PlatformInventoryAccess stub(IItemHandler handler) {
		ForgeInventoryChangeTracker tr = new ForgeInventoryChangeTracker(handler);
		return new ForgeInventoryAccess() {
			@Override
			public IInventoryChangeTracker tracker() {
				return tr;
			}

			@Deprecated
			@Override
			public IItemHandler get() {
				return handler;
			}

			@Override
			public IInventoryAccess getRootHandler(Set<IProxy> dejaVu) {
				return this;
			}
		};
	}

	private static PlatformInventoryAccess chest(Item item, int count) {
		ItemStackHandler inv = new ItemStackHandler(27);
		inv.setStackInSlot(3, new ItemStack(item, count));
		return stub(inv);
	}

	private static int count(IItemHandler h, Item item) {
		int n = 0;
		for (int i = 0; i < h.getSlots(); i++) {
			ItemStack s = h.getStackInSlot(i);
			if (s.is(item))n += s.getCount();
		}
		return n;
	}

	/** Builds {@code net} with {@code members} {@link #BUILDS} times; the sizes must stay as after the first build. */
	private static void buildsDoNotGrow(GameTestHelper h, List<IInventoryAccess> members, Net net) {
		List<Integer> sizes = new ArrayList<>();
		for (int b = 0; b < BUILDS; b++) {
			net.setConnected(new ArrayList<>(members));
			sizes.add(net.getSlots());
		}
		for (int b = 1; b < BUILDS; b++) {
			GameTestHelpers.assertTrue(h, sizes.get(b).equals(sizes.get(0)), "the network grew after its first build, sizes per build: " + sizes);
		}
		GameTestHelpers.assertValueEqual(h, count(net, Items.DIAMOND), 5, "diamonds reachable through the network (the chest's 5, once), sizes per build: " + sizes);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void loopAfterChestDoesNotGrow(GameTestHelper h) {
		Net net = new Net();
		buildsDoNotGrow(h, List.of(chest(Items.DIAMOND, 5), stub(new Wrapper(net))), net);
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void loopBeforeChestDoesNotGrow(GameTestHelper h) {
		Net net = new Net();
		buildsDoNotGrow(h, List.of(stub(new Wrapper(net)), chest(Items.DIAMOND, 5)), net);
		h.succeed();
	}

	/** Two networks that include each other, built in turn: neither may grow after its first two builds. */
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void twoNetworksIncludingEachOtherDoNotGrow(GameTestHelper h) {
		Net a = new Net();
		Net b = new Net();
		List<IInventoryAccess> ma = List.of(chest(Items.DIAMOND, 5), stub(new Wrapper(b)));
		List<IInventoryAccess> mb = List.of(chest(Items.EMERALD, 7), stub(new Wrapper(a)));
		List<Integer> sa = new ArrayList<>(), sb = new ArrayList<>();
		for (int i = 0; i < BUILDS; i++) {
			a.setConnected(new ArrayList<>(ma));
			sa.add(a.getSlots());
			b.setConnected(new ArrayList<>(mb));
			sb.add(b.getSlots());
		}
		String sizes = "sizes per build, A: " + sa + ", B: " + sb;
		for (int i = 2; i < BUILDS; i++) {
			GameTestHelpers.assertTrue(h, sa.get(i).equals(sa.get(1)) && sb.get(i).equals(sb.get(1)), "a network grew after its first two builds, " + sizes);
		}
		GameTestHelpers.assertValueEqual(h, count(a, Items.DIAMOND), 5, "diamonds reachable through A (its chest's 5, once), " + sizes);
		GameTestHelpers.assertValueEqual(h, count(b, Items.EMERALD), 7, "emeralds reachable through B (its chest's 7, once), " + sizes);
		h.succeed();
	}

	/**
	 * Two networks that include each other and each have a view of themselves first: each view reads 0 while its own
	 * network is rebuilt and has slots afterwards. Neither may grow after its first two builds.
	 */
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void twoNetworksWithOwnViewsDoNotGrow(GameTestHelper h) {
		Net a = new Net();
		Net b = new Net();
		List<IInventoryAccess> ma = List.of(stub(new Wrapper(a)), chest(Items.DIAMOND, 5), stub(new Wrapper(b)));
		List<IInventoryAccess> mb = List.of(stub(new Wrapper(b)), chest(Items.EMERALD, 7), stub(new Wrapper(a)));
		List<Integer> sa = new ArrayList<>(), sb = new ArrayList<>();
		for (int i = 0; i < BUILDS; i++) {
			a.setConnected(new ArrayList<>(ma));
			sa.add(a.getSlots());
			b.setConnected(new ArrayList<>(mb));
			sb.add(b.getSlots());
		}
		String sizes = "sizes per build, A: " + sa + ", B: " + sb;
		for (int i = 2; i < BUILDS; i++) {
			GameTestHelpers.assertTrue(h, sa.get(i).equals(sa.get(1)) && sb.get(i).equals(sb.get(1)), "a network grew after its first two builds, " + sizes);
		}
		GameTestHelpers.assertValueEqual(h, count(a, Items.DIAMOND), 5, "diamonds reachable through A (its chest's 5, once), " + sizes);
		GameTestHelpers.assertValueEqual(h, count(b, Items.EMERALD), 7, "emeralds reachable through B (its chest's 7, once), " + sizes);
		h.succeed();
	}

	/** A handler without slots until it is switched on, like an inventory whose chunk is fully loaded again. */
	private static final class LateHandler extends ItemStackHandler {
		boolean on;

		LateHandler() {
			super(27);
		}

		@Override
		public int getSlots() {
			return on ? super.getSlots() : 0;
		}
	}

	/**
	 * A left-out inventory that comes back must get into the table, also beside a view of the network itself.
	 *
	 * @param lateFirst members [late, own view, chest] instead of [own view, late, chest]
	 * @param size      slots after it came back, from the code: with the view first, it reads 0 during the refresh and
	 *                  stays out (27 + 27); with the late handler first, the view reads the 27 slots counted so far and
	 *                  is added (27 + 27 + 27)
	 * @param diamondAt the network slot of the chest's slot 3
	 */
	private static void comesBack(GameTestHelper h, boolean lateFirst, int size, int diamondAt) {
		Net net = new Net();
		LateHandler late = new LateHandler();
		late.setStackInSlot(4, new ItemStack(Items.GOLD_INGOT, 1));
		PlatformInventoryAccess view = stub(new Wrapper(net)), lateAccess = stub(late), chest = chest(Items.DIAMOND, 5);
		List<IInventoryAccess> members = lateFirst ? List.of(lateAccess, view, chest) : List.of(view, lateAccess, chest);
		// Several builds first, so a view that is already marked must not hide the inventory that comes back later
		for (int b = 0; b < 3; b++) {
			net.setConnected(new ArrayList<>(members));
			GameTestHelpers.assertValueEqual(h, net.getSlots(), 27, "slots after build " + (b + 1) + " with the late handler off (only the chest)");
		}
		late.on = true;
		List<Integer> sizes = new ArrayList<>();
		for (int b = 0; b < BUILDS; b++) {
			net.setConnected(new ArrayList<>(members));
			sizes.add(net.getSlots());
		}
		for (int s : sizes)GameTestHelpers.assertTrue(h, s == size, "slots per build after it came back: " + sizes + ", expected " + size + " each");
		ItemStack gold = net.getStackInSlot(4);
		GameTestHelpers.assertTrue(h, gold.is(Items.GOLD_INGOT) && gold.getCount() == 1, "network slot 4 must be the late handler's slot 4 (1 gold ingot), is " + gold);
		ItemStack diamonds = net.getStackInSlot(diamondAt);
		GameTestHelpers.assertTrue(h, diamonds.is(Items.DIAMOND) && diamonds.getCount() == 5, "network slot " + diamondAt + " must be the chest's slot 3 (5 diamonds), is " + diamonds);
		GameTestHelpers.assertValueEqual(h, count(net, Items.GOLD_INGOT), 1, "gold ingots reachable through the network (once)");
		GameTestHelpers.assertValueEqual(h, count(net, Items.DIAMOND), 5, "diamonds reachable through the network (once)");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void comesBackBesideOwnView(GameTestHelper h) {
		comesBack(h, false, 54, 30);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void comesBackBeforeOwnView(GameTestHelper h) {
		comesBack(h, true, 81, 57);
	}

	/** A chest handler that switches {@code x} on at its first slot count after it was armed. */
	private static final class Trigger extends ItemStackHandler {
		final LateHandler x;
		boolean armed;

		Trigger(LateHandler x) {
			super(27);
			this.x = x;
		}

		@Override
		public int getSlots() {
			if (armed) {
				armed = false;
				x.on = true;
			}
			return super.getSlots();
		}
	}

	/**
	 * An inventory that gets its slots during a refresh, after its own turn (here another member switches it on, as a
	 * chunk loaded by another mod's handler could), is a real inventory: it must get into the table at the next build.
	 */
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void foundWhenItComesBackDuringRefresh(GameTestHelper h) {
		Net net = new Net();
		LateHandler x = new LateHandler();
		x.setStackInSlot(4, new ItemStack(Items.GOLD_INGOT, 1));
		Trigger trigger = new Trigger(x);
		trigger.setStackInSlot(3, new ItemStack(Items.DIAMOND, 5));
		List<IInventoryAccess> members = List.of(stub(x), stub(trigger));
		// Nothing before the refresh loop asks a member's slot count (same members check, overlaps of block
		// accesses only, tracker reset), so the trigger fires in the loop, after X was read with 0 slots.
		trigger.armed = true;
		net.setConnected(new ArrayList<>(members));
		GameTestHelpers.assertTrue(h, x.on && !trigger.armed, "the trigger must have fired during the first build");
		GameTestHelpers.assertValueEqual(h, net.getSlots(), 27, "slots after the first build (X had 0 slots in the loop, only the trigger's 27)");
		List<Integer> sizes = new ArrayList<>();
		for (int b = 0; b < BUILDS; b++) {
			net.setConnected(new ArrayList<>(members));
			sizes.add(net.getSlots());
		}
		for (int s : sizes)GameTestHelpers.assertTrue(h, s == 54, "slots per build after the first: " + sizes + ", expected 54 each");
		ItemStack gold = net.getStackInSlot(4);
		GameTestHelpers.assertTrue(h, gold.is(Items.GOLD_INGOT) && gold.getCount() == 1, "network slot 4 must be X's slot 4 (1 gold ingot), is " + gold);
		ItemStack diamonds = net.getStackInSlot(30);
		GameTestHelpers.assertTrue(h, diamonds.is(Items.DIAMOND) && diamonds.getCount() == 5, "network slot 30 must be the trigger's slot 3 (5 diamonds), is " + diamonds);
		h.succeed();
	}
}
