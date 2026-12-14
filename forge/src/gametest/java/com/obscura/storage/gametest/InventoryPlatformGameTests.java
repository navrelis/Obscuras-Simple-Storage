package com.obscura.storage.gametest;

import com.obscura.storage.inventory.*;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestNamespace;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;

import static com.obscura.storage.gametest.GameTestUtil.*;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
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
@GameTestNamespace(StorageMod.modid)
public class InventoryPlatformGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	private static BlockInventoryAccess access(GameTestHelper h, BlockPos rel, Direction side) {
		BlockInventoryAccess a = new ForgeBlockInventoryAccess();
		a.onLoad(h.getLevel(), h.absolutePos(rel), side, () -> true);
		return a;
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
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
		GameTestHelpers.assertTrue(h, l != null && l == r, "both halves of a double chest must be one inventory");
		GameTestHelpers.assertTrue(h, s != null && s == s2, "one chest seen from two sides must be one inventory");
		GameTestHelpers.assertTrue(h, s != l, "different chests must stay different");

		Object fUp = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.UP));
		Object fUp2 = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.UP));
		Object fDown = ForgeMultiInventoryAccess.storageIdentity(access(h, furnace, Direction.DOWN));
		GameTestHelpers.assertTrue(h, fUp != null && fUp == fUp2, "the same face of a furnace must be one inventory");
		GameTestHelpers.assertTrue(h, fUp != fDown, "different faces of a furnace expose different slots and must both stay");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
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
			GameTestHelpers.assertValueEqual(h, tr.countItems(iron), 15L, "iron counted");
			GameTestHelpers.assertValueEqual(h, tr.streamWrappedStacks(false).count(), 3L, "tracked stacks");
			Container c = GameTestUtil.container(h, pos);
			c.setItem(20, new ItemStack(Items.IRON_INGOT, 7));
			c.setChanged();
		})
		.thenIdle(1)
		.thenExecute(() -> {
			IInventoryChangeTracker tr = acc.tracker();
			long v2 = tr.getChangeTracker(h.getLevel());
			GameTestHelpers.assertTrue(h, v2 != v[0], "a change must be reported");
			GameTestHelpers.assertValueEqual(h, tr.countItems(iron), 22L, "iron after adding 7");
			// A slot handed out by the tracker, and continuing the search after it
			InventorySlot first = tr.findSlot(s -> s.getStack().is(Items.IRON_INGOT), false);
			GameTestHelpers.assertTrue(h, first != null && tr.owns(first), "first iron slot");
			InventorySlot next = tr.findSlotAfter(first, s -> s.getStack().is(Items.IRON_INGOT), false, false);
			GameTestHelpers.assertTrue(h, next != null && ((ForgeInventorySlot) next).getId() > ((ForgeInventorySlot) first).getId(), "search continues after the slot");
			// Replace the chest with an empty hopper (5 slots): the new handler holds nothing. Empty
			// the chest first, or its dropped items land in the hopper.
			GameTestUtil.container(h, pos).clearContent();
			h.setBlock(pos, Blocks.HOPPER);
		})
		.thenIdle(1)
		.thenExecute(() -> {
			IInventoryChangeTracker tr = acc.tracker();
			tr.getChangeTracker(h.getLevel());
			GameTestHelpers.assertValueEqual(h, tr.countItems(iron), 0L, "iron after the chest was replaced by an empty hopper");
			GameTestHelpers.assertValueEqual(h, tr.streamWrappedStacks(false).count(), 0L, "tracked stacks after the replacement");
		})
		.thenSucceed();
	}

	// ---- Two faces of one sided block on one network ----
	// Target block at (4,4,4) with a cable connector below it (bottom face), one west of it (west
	// face) and one east of it (east face: the same slots as the west face). The connectors'
	// cables run down to a Connector at (3,2,4) with a terminal on top.
	private static final BlockPos SIDED = new BlockPos(4, 4, 4);
	private static final BlockPos SIDED_CONNECTOR = new BlockPos(3, 2, 4);
	private static final BlockPos SIDED_TERMINAL = new BlockPos(3, 3, 4);

	private static void buildSidedNetwork(GameTestHelper h) {
		h.setBlock(SIDED_CONNECTOR, Content.connector.get());
		terminalAbove(h, SIDED_TERMINAL);
		BlockPos[] cables = {
				new BlockPos(4, 2, 4), new BlockPos(5, 2, 4), new BlockPos(6, 2, 4), new BlockPos(6, 3, 4), new BlockPos(6, 4, 4),
				new BlockPos(2, 2, 4), new BlockPos(2, 3, 4), new BlockPos(2, 4, 4)};
		for (BlockPos c : cables)place(h, c, Content.invCable.get());
		BlockPos[] connectors = {new BlockPos(4, 3, 4), new BlockPos(3, 4, 4), new BlockPos(5, 4, 4)};
		Direction[] facing = {Direction.UP, Direction.EAST, Direction.WEST};
		for (int i = 0; i < connectors.length; i++) {
			h.setBlock(connectors[i], Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, facing[i]));
		}
		for (BlockPos c : cables)refreshShape(h, c);
		for (BlockPos c : connectors)refreshShape(h, c);
	}

	/** Whether the network has settled: bottom face and side face are members, the two equal side faces are one. */
	private static boolean sidedNetworkReady(GameTestHelper h) {
		InventoryConnectorBlockEntity conn = GameTestHelpers.blockEntity(h, SIDED_CONNECTOR);
		return conn.getMergedHandler() instanceof MultiInventoryAccess m && m.getInventoryCount() == 2;
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void furnaceFacesAreCountedOnce(GameTestHelper h) {
		// Bottom face: result (2) and fuel (1). Side face: fuel (1). The fuel slot is on both.
		h.setBlock(SIDED, Blocks.FURNACE);
		Container furnace = container(h, SIDED);
		furnace.setItem(1, new ItemStack(Items.COAL, 5));
		furnace.setItem(2, new ItemStack(Items.IRON_INGOT, 3));
		furnace.setChanged();
		buildSidedNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, SIDED_TERMINAL);
		StoredItemStack iron = new StoredItemStack(new ItemStack(Items.IRON_INGOT));
		h.startSequence()
		.thenWaitUntil(() -> {
			GameTestHelpers.assertTrue(h, sidedNetworkReady(h), "network must hold the bottom and the side face (the two side faces are one)");
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 3L, "result slot seen through the bottom face");
		})
		.thenExecute(() -> {
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.COAL), 5L, "fuel is on two faces and must be counted once, not twice");
			GameTestHelpers.assertValueEqual(h, te.getSlotCount(), 2, "result + fuel, the fuel slot counted once");
			// Both faces stay usable: fuel goes in, the result can be taken out through the bottom face
			StoredItemStack rest = te.pushStack(new StoredItemStack(new ItemStack(Items.COAL), 3));
			GameTestHelpers.assertTrue(h, rest == null, "coal push left a remainder");
			GameTestHelpers.assertValueEqual(h, count(furnace, Items.COAL), 8, "coal in the furnace");
			StoredItemStack pulled = te.pullStack(iron, 2);
			GameTestHelpers.assertTrue(h, pulled != null && pulled.getQuantity() == 2, "result pulled through the bottom face");
			GameTestHelpers.assertValueEqual(h, count(furnace, Items.IRON_INGOT), 1, "iron left in the result slot");
		})
		.thenWaitUntil(() -> {
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.COAL), 8L, "fuel after the push");
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 1L, "result after the pull");
		})
		.thenSucceed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void brewingStandFacesAreCountedOnce(GameTestHelper h) {
		// Bottom face: bottles (0, 1, 2) + ingredient (3). Side face: bottles (0, 1, 2) + fuel (4).
		h.setBlock(SIDED, Blocks.BREWING_STAND);
		Container stand = container(h, SIDED);
		for (int i = 0; i < 3; i++)stand.setItem(i, new ItemStack(Items.GLASS_BOTTLE));
		stand.setItem(3, new ItemStack(Items.SUGAR, 2));
		stand.setChanged();
		buildSidedNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, SIDED_TERMINAL);
		h.succeedWhen(() -> {
			GameTestHelpers.assertTrue(h, sidedNetworkReady(h), "network must hold the bottom and the side face (the two side faces are one)");
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.GLASS_BOTTLE), 3L, "bottles are on both faces and must be counted once");
			GameTestHelpers.assertValueEqual(h, terminalCount(te, Items.SUGAR), 2L, "ingredient seen through the bottom face");
			GameTestHelpers.assertValueEqual(h, te.getSlotCount(), 5, "5 slots in total, the 3 shared ones counted once");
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

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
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
			GameTestHelpers.assertTrue(h, got.isEmpty() || got.is(Items.DIAMOND), "only diamonds may come out: " + got);
			GameTestHelpers.assertValueEqual(h, got.getCount() + countIn(inv, Items.DIAMOND), 3, "diamonds taken + left");
			GameTestHelpers.assertTrue(h, InventorySlot.takeOrphans().isEmpty(), "nothing orphaned");
		})
		.thenIdle(1)
		.thenExecute(() -> {
			acc.tracker().getChangeTracker(h.getLevel());
			GameTestHelpers.assertValueEqual(h, acc.tracker().countItems(new StoredItemStack(new ItemStack(Items.DIAMOND))), (long) countIn(inv, Items.DIAMOND), "the next scan sees the smaller handler");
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
		GameTestHelpers.assertTrue(h, got.isEmpty() || got.is(Items.DIAMOND), "only diamonds may come out: " + got);
		int orphans = 0;
		for (ItemStack o : InventorySlot.takeOrphans())orphans += o.getCount();
		GameTestHelpers.assertValueEqual(h, got.getCount() + countIn(inv, Items.DIAMOND) + countIn(inv, Items.COBBLESTONE) + orphans, 5, "items out + in the handler + handed on as orphans");
		GameTestHelpers.assertValueEqual(h, orphans, takeBack ? 0 : 5, "orphans");
		h.succeed();
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void pullFromAHandlerThatGivesSomethingElse(GameTestHelper h) {
		lyingHandler(h, true);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void pullFromAHandlerThatGivesSomethingElseAndRefusesItBack(GameTestHelper h) {
		lyingHandler(h, false);
	}

	/** A slot that gives nothing (emptied after the scan) before one that gives something: nothing may vanish. */
	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 40)
	public void pullAfterAnEmptiedSlotKeepsItems(GameTestHelper h) {
		ItemStackHandler inv = new ItemStackHandler(3);
		inv.setStackInSlot(0, new ItemStack(Items.DIAMOND, 5));
		inv.setStackInSlot(1, new ItemStack(Items.DIAMOND, 5));
		PlatformInventoryAccess acc = stub(inv);
		acc.tracker().getChangeTracker(h.getLevel());
		inv.setStackInSlot(0, ItemStack.EMPTY);
		ItemStack got = acc.pullMatchingStack(new ItemStack(Items.DIAMOND), 64);
		GameTestHelpers.assertTrue(h, got.is(Items.DIAMOND) && got.getCount() == 5, "the 5 diamonds of the second slot: " + got);
		GameTestHelpers.assertValueEqual(h, countIn(inv, Items.DIAMOND), 0, "diamonds left");
		h.succeed();
	}
}
