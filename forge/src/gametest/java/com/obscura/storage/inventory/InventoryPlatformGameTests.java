package com.obscura.storage.inventory;

import java.util.ArrayList;
import java.util.List;
import java.util.Collection;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.block.entity.IInventoryConnector;
import com.obscura.storage.platform.services.IStorageHelper;
import com.obscura.storage.inventory.MultiInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import static com.obscura.storage.gametest.GameTestUtil.eq;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import static com.obscura.storage.gametest.GameTestUtil.*;

import com.obscura.storage.StorageMod;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.gametest.GameTestUtil;
import com.obscura.storage.inventory.IInventoryAccess.IInventoryChangeTracker;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeBlockInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeInventoryAccess;
import com.obscura.storage.forge.inventory.ForgeInventoryChangeTracker;
import com.obscura.storage.forge.inventory.ForgeInventorySlot;
import com.obscura.storage.forge.inventory.ForgeMultiInventoryAccess;

/**
 * Forge only: the IItemHandler platform layer (inventory identity used for deduplication, and the
 * change tracker), in the same package as the package-private hooks it checks.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class InventoryPlatformGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY;
	/** Own batch: these must not run beside InventoryLinkGameTests. */
	private static final String BATCH = "new_engine";

	private static BlockInventoryAccess access(GameTestHelper h, BlockPos rel, Direction side) {
		BlockInventoryAccess a = new ForgeBlockInventoryAccess();
		a.onLoad(h.getLevel(), h.absolutePos(rel), side, () -> true);
		return a;
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void inventoryIdentity(GameTestHelper h) {
		BlockPos left = new BlockPos(2, 2, 2);
		GameTestUtil.doubleChest(h, left);
		BlockPos single = new BlockPos(2, 2, 5);
		GameTestUtil.chest(h, single);
		BlockPos furnace = new BlockPos(5, 2, 5);
		h.setBlock(furnace, Blocks.FURNACE);

		Object l = ForgeMultiInventoryAccess.storageIdentity(access(h, left, Direction.UP));
		Object r = ForgeMultiInventoryAccess.storageIdentity(access(h, left.east(), Direction.NORTH));
		Object s = ForgeMultiInventoryAccess.storageIdentity(access(h, single, Direction.UP));
		Object s2 = ForgeMultiInventoryAccess.storageIdentity(access(h, single, Direction.WEST));
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, l != null && l == r, "both halves of a double chest must be one inventory");
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, s != null && s == s2, "one chest seen from two sides must be one inventory");
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, s != l, "different chests must stay different");

		Object fUp = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.UP));
		Object fUp2 = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.UP));
		Object fDown = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.DOWN));
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, fUp != null && fUp == fUp2, "the same face of a furnace must be one inventory");
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, fUp != fDown, "different faces of a furnace expose different slots and must both stay");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 100)
	public void trackerCountsAndShrinks(GameTestHelper h) {
		BlockPos pos = new BlockPos(3, 2, 3);
		GameTestUtil.chest(h, pos, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.IRON_INGOT, 5), new ItemStack(Items.COBBLESTONE, 3));
		BlockInventoryAccess acc = access(h, pos, Direction.UP);
		StoredItemStack iron = new StoredItemStack(new ItemStack(Items.IRON_INGOT));
		long[] v = new long[1];
		h.startSequence()
		.thenExecute(() -> {
			IInventoryChangeTracker tr = acc.tracker();
			v[0] = tr.getChangeTracker(h.getLevel());
			eq(tr.countItems(iron), 15L, "iron counted");
			eq(tr.streamWrappedStacks(false).count(), 3L, "tracked stacks");
			Container c = GameTestUtil.container(h, pos);
			c.setItem(20, new ItemStack(Items.IRON_INGOT, 7));
			c.setChanged();
		})
		.thenIdle(1)
		.thenExecute(() -> {
			IInventoryChangeTracker tr = acc.tracker();
			long v2 = tr.getChangeTracker(h.getLevel());
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, v2 != v[0], "a change must be reported");
			eq(tr.countItems(iron), 22L, "iron after adding 7");
			// A slot handed out by the tracker, and continuing the search after it
			InventorySlot first = tr.findSlot(s -> s.getStack().is(Items.IRON_INGOT), false);
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, first != null && tr.owns(first), "first iron slot");
			InventorySlot next = tr.findSlotAfter(first, s -> s.getStack().is(Items.IRON_INGOT), false, false);
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, next != null && ((ForgeInventorySlot) next).getId() > ((ForgeInventorySlot) first).getId(), "search continues after the slot");
			// Replace the chest with an empty hopper (5 slots): the new handler holds nothing. Empty
			// the chest first, or its dropped items land in the hopper.
			GameTestUtil.container(h, pos).clearContent();
			h.setBlock(pos, Blocks.HOPPER);
		})
		.thenIdle(1)
		.thenExecute(() -> {
			IInventoryChangeTracker tr = acc.tracker();
			tr.getChangeTracker(h.getLevel());
			eq(tr.countItems(iron), 0L, "iron after the chest was replaced by an empty hopper");
			eq(tr.streamWrappedStacks(false).count(), 0L, "tracked stacks after the replacement");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 100)
	public void unchangedComposterKeepsItsSlot(GameTestHelper h) {
		BlockPos composter = new BlockPos(3, 2, 3);
		h.setBlock(composter, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 8));// gives bone meal
		List<IInventoryAccess> accesses = new ArrayList<>();
		for (boolean filtered : new boolean[] {false, true}) {
			BlockInventoryAccess block = access(h, composter, Direction.DOWN);
			accesses.add(filtered ? IStorageHelper.INSTANCE.filtered(block, new IFilter.MultiFilter()) : block);
		}
		long[] change = new long[accesses.size()];
		InventorySlot[] slots = new InventorySlot[change.length];
		h.startSequence()
		.thenExecute(() -> {
			for (int i = 0; i < slots.length; i++) {
				change[i] = accesses.get(i).tracker().getChangeTracker(h.getLevel());
				slots[i] = accesses.get(i).tracker().findSlot(s -> true, false);
				com.obscura.storage.gametest.GameTestUtil.assertTrue(h, slots[i] != null, "no slot found in " + accesses.get(i));
			}
		})
		.thenExecuteFor(10, () -> {
			for (int i = 0; i < slots.length; i++) {
				eq(accesses.get(i).tracker().getChangeTracker(h.getLevel()), change[i], "change of " + accesses.get(i));
				com.obscura.storage.gametest.GameTestUtil.assertTrue(h, accesses.get(i).tracker().isCurrent(slots[i]), "the kept slot is not current: " + accesses.get(i));
			}
		})
		.thenSucceed();
	}

	// ---- Two faces of one sided block on one network ----
	// One sided block with three accesses: bottom face, west face and east face (the same slots as the west face)
	private static final BlockPos SIDED = new BlockPos(4, 4, 4);

	// 1.20.1: the block entities still run the old engine, so the network is built here instead of read from a terminal
	private static MultiInventoryAccess sidedNetwork(GameTestHelper h) {
		List<IInventoryAccess> members = List.of(access(h, SIDED, Direction.DOWN), access(h, SIDED, Direction.WEST), access(h, SIDED, Direction.EAST));
		IInventoryConnector connector = new IInventoryConnector() {
			@Override
			public IInventoryAccess getMergedHandler() {
				return null;
			}

			@Override
			public Collection<IInventoryAccess> getConnectedInventories() {
				return members;
			}

			@Override
			public Collection<IInventoryConnector> getConnectedConnectors() {
				return List.of();
			}

			@Override
			public boolean hasConnectedInventories() {
				return true;
			}
		};
		MultiInventoryAccess m = IStorageHelper.INSTANCE.multi();
		m.build(connector, List.of());
		return m;
	}

	private static long networkCount(GameTestHelper h, MultiInventoryAccess m, Item item) {
		m.tracker().getChangeTracker(h.getLevel());
		return m.tracker().streamWrappedStacks(false).filter(s -> s.getStack().is(item)).mapToLong(StoredItemStack::getQuantity).sum();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 400)
	public void furnaceFacesAreCountedOnce(GameTestHelper h) {
		// Bottom face: result (2) and fuel (1). Side face: fuel (1). The fuel slot is on both.
		h.setBlock(SIDED, Blocks.FURNACE);
		Container furnace = container(h, SIDED);
		furnace.setItem(1, new ItemStack(Items.COAL, 5));
		furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
		furnace.setChanged();
		MultiInventoryAccess te = sidedNetwork(h);
		StoredItemStack iron = new StoredItemStack(new ItemStack(Items.IRON_INGOT));
		h.startSequence()
		.thenWaitUntil(() -> {
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, te.getInventoryCount() == 2, "network must hold the bottom and the side face (the two side faces are one)");
			eq(networkCount(h, te, Items.IRON_INGOT), 3L, "result slot seen through the bottom face");
		})
		.thenExecute(() -> {
			eq(networkCount(h, te, Items.COAL), 5L, "fuel is on two faces and must be counted once, not twice");
			eq(te.getSlotCount(), 2, "result + fuel, the fuel slot counted once");
			// Both faces stay usable: fuel goes in, the result can be taken out through the bottom face
			ItemStack rest = te.pushStack(new ItemStack(Items.COAL, 3));
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, rest.isEmpty(), "coal push left a remainder");
			eq(count(furnace, Items.COAL), 8, "coal in the furnace");
			ItemStack pulled = te.pullMatchingStack(iron.getStack(), 2);
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, pulled.getCount() == 2, "result pulled through the bottom face");
			eq(count(furnace, Items.IRON_INGOT), 1, "iron left in the result slot");
		})
		.thenWaitUntil(() -> {
			eq(networkCount(h, te, Items.COAL), 8L, "fuel after the push");
			eq(networkCount(h, te, Items.IRON_INGOT), 1L, "result after the pull");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 400)
	public void brewingStandFacesAreCountedOnce(GameTestHelper h) {
		// Bottom face: bottles (0, 1, 2) + ingredient (3). Side face: bottles (0, 1, 2) + fuel (4).
		h.setBlock(SIDED, Blocks.BREWING_STAND);
		Container stand = container(h, SIDED);
		for (int i = 0; i < 3; i++)stand.setItem(i, new ItemStack(Items.GLASS_BOTTLE));
		stand.setItem(3, new ItemStack(Items.SUGAR, 2));
		stand.setChanged();
		MultiInventoryAccess te = sidedNetwork(h);
		h.succeedWhen(() -> {
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, te.getInventoryCount() == 2, "network must hold the bottom and the side face (the two side faces are one)");
			eq(networkCount(h, te, Items.GLASS_BOTTLE), 3L, "bottles are on both faces and must be counted once");
			eq(networkCount(h, te, Items.SUGAR), 2L, "ingredient seen through the bottom face");
			eq(te.getSlotCount(), 5, "5 slots in total, the 3 shared ones counted once");
		});
	}
	// ---- Taking from a slot the tracker remembers, after the handler changed under it ----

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

	private static int countIn(IItemHandler h, Item item) {
		int n = 0;
		for (int i = 0; i < h.getSlots(); i++)if (h.getStackInSlot(i).is(item))n += h.getStackInSlot(i).getCount();
		return n;
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void pullFromAHandlerThatGotSmaller(GameTestHelper h) {
		ItemStackHandler inv = new ItemStackHandler(27);
		inv.setStackInSlot(20, new ItemStack(Items.DIAMOND, 7));
		PlatformInventoryAccess acc = stub(inv);
		h.startSequence()
		.thenExecute(() -> {
			acc.tracker().getChangeTracker(h.getLevel());
			inv.setSize(5);// empties it
			inv.setStackInSlot(0, new ItemStack(Items.DIAMOND, 3));
			ItemStack got = acc.pullMatchingStack(new ItemStack(Items.DIAMOND), 64);
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, got.isEmpty() || got.is(Items.DIAMOND), "only diamonds may come out: " + got);
			eq(got.getCount() + countIn(inv, Items.DIAMOND), 3, "diamonds taken + left");
			com.obscura.storage.gametest.GameTestUtil.assertTrue(h, InventorySlot.takeOrphans().isEmpty(), "nothing orphaned");
		})
		.thenIdle(1)
		.thenExecute(() -> {
			acc.tracker().getChangeTracker(h.getLevel());
			eq(acc.tracker().countItems(new StoredItemStack(new ItemStack(Items.DIAMOND))), (long) countIn(inv, Items.DIAMOND), "the next scan sees the smaller handler");
		})
		.thenSucceed();
	}

	/** Its real extraction turns the diamonds into cobblestone first, unlike its simulation; it may refuse to take anything back. */
	private static final class LyingHandler extends ItemStackHandler {
		private final boolean takeBack;

		LyingHandler(boolean takeBack) {
			super(3);
			this.takeBack = takeBack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			ItemStack in = getStackInSlot(slot);
			if (!simulate && in.is(Items.DIAMOND))setStackInSlot(slot, new ItemStack(Items.COBBLESTONE, in.getCount()));
			return super.extractItem(slot, amount, simulate);
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return takeBack ? super.insertItem(slot, stack, simulate) : stack;
		}
	}

	private static void lyingHandler(GameTestHelper h, boolean takeBack) {
		LyingHandler inv = new LyingHandler(takeBack);
		inv.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
		PlatformInventoryAccess acc = stub(inv);
		acc.tracker().getChangeTracker(h.getLevel());
		InventorySlot.takeOrphans();
		ItemStack got = acc.pullMatchingStack(new ItemStack(Items.DIAMOND), 64);
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, got.isEmpty() || got.is(Items.DIAMOND), "only diamonds may come out: " + got);
		int orphans = 0;
		for (ItemStack o : InventorySlot.takeOrphans())orphans += o.getCount();
		eq(got.getCount() + countIn(inv, Items.DIAMOND) + countIn(inv, Items.COBBLESTONE) + orphans, 5, "items out + in the handler + handed on as orphans");
		eq(orphans, takeBack ? 0 : 5, "orphans");
		h.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void pullFromAHandlerThatGivesSomethingElse(GameTestHelper h) {
		lyingHandler(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void pullFromAHandlerThatGivesSomethingElseAndRefusesItBack(GameTestHelper h) {
		lyingHandler(h, false);
	}

	/** A slot that gives nothing (emptied after the scan) before one that gives something: nothing may vanish. */
	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH, timeoutTicks = 40)
	public void pullAfterAnEmptiedSlotKeepsItems(GameTestHelper h) {
		ItemStackHandler inv = new ItemStackHandler(3);
		inv.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
		inv.setStackInSlot(1, new ItemStack(Items.DIAMOND, 5));
		PlatformInventoryAccess acc = stub(inv);
		acc.tracker().getChangeTracker(h.getLevel());
		inv.setStackInSlot(0, ItemStack.EMPTY);
		ItemStack got = acc.pullMatchingStack(new ItemStack(Items.DIAMOND), 64);
		com.obscura.storage.gametest.GameTestUtil.assertTrue(h, got.is(Items.DIAMOND) && got.getCount() == 5, "the 5 diamonds of the second slot: " + got);
		eq(countIn(inv, Items.DIAMOND), 0, "diamonds left");
		h.succeed();
	}
}
