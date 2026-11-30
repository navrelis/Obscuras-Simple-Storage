package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.InventorySlot;
import com.obscura.storage.inventory.PlatformFilteredInventoryAccess;
import com.obscura.storage.inventory.PlatformInventoryAccess.BlockInventoryAccess;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.inventory.filter.IFilter;
import com.obscura.storage.util.HopperMode;

/**
 * Nothing is taken from or inserted into an inventory that is gone: a connector of the same network was removed, half
 * a double chest was removed, replaced or put back in the same tick, or the slot a hopper kept changed after the
 * scan. Loader independent except for the class header.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class RemovedSourceGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	// Network A: box, connector, terminal. The second connector shares A's cable and has its own box.
	private static final BlockPos BOX = new BlockPos(1, 2, 2);
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 3);
	private static final BlockPos CABLE = new BlockPos(2, 2, 3);
	private static final BlockPos CONNECTOR_B = new BlockPos(3, 2, 3);
	private static final BlockPos BOX_B = new BlockPos(4, 2, 3);

	// A hopper that takes from the network on its cable
	private static final BlockPos HOPPER_CABLE = new BlockPos(1, 3, 3);
	private static final BlockPos HOPPER = new BlockPos(2, 3, 3);
	private static final BlockPos TARGET = new BlockPos(3, 3, 3);

	/** Only tells clients: the neighbours do not react, like a block changed by a structure or an edit tool. */
	private static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

	private static void box(GameTestHelper h, BlockPos pos, ItemStack... stacks) {
		h.setBlock(pos, Blocks.SHULKER_BOX);
		fill(h, pos, stacks);
	}

	/** Breaks the block like a player does: a shulker box drops with its contents, its block entity keeps them too. */
	private static void breakBlock(GameTestHelper h, BlockPos pos) {
		h.getLevel().destroyBlock(h.absolutePos(pos), true);
	}

	/** Every dropped diamond nearby, also inside dropped shulker boxes. */
	private static int droppedDiamonds(GameTestHelper h) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(BOX_B)).inflate(2))) {
			if (e.getItem().is(Items.DIAMOND))n += e.getItem().getCount();
			n += e.getItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().filter(i -> i.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
		}
		return n;
	}

	// ---- Two connectors on one cable: the second one and its box go, network A is used in the same tick ----

	private static void secondConnectorRemoved(GameTestHelper h, boolean connectorFirst, boolean push) {
		ItemStack[] full = new ItemStack[27];
		for (int i = 0; i < 26; i++)full[i] = new ItemStack(Items.DIRT, 64);
		full[26] = new ItemStack(Items.DIAMOND, 24);
		box(h, BOX, full);// room for 40 diamonds
		box(h, BOX_B, new ItemStack(Items.DIAMOND, 10));
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(CONNECTOR_B, Content.connector.get());
		terminalAbove(h, TERMINAL);
		place(h, CABLE, Content.invCable.get());
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 34L, "network ready"))
		.thenExecute(() -> {
			int all = 34;
			try {
				if (connectorFirst) {
					h.setBlock(CONNECTOR_B, Blocks.AIR);
					breakBlock(h, BOX_B);
				} else {
					breakBlock(h, BOX_B);
					h.setBlock(CONNECTOR_B, Blocks.AIR);
					// Another box in its place: the network looks at it, then it goes too
					box(h, BOX_B, new ItemStack(Items.DIAMOND, 10));
					all += 10;
					te.pullStack(new StoredItemStack(new ItemStack(Items.EMERALD)), 1);
					breakBlock(h, BOX_B);
				}
				int have;
				if (push) {
					all += 64;
					have = te.pushStack(new ItemStack(Items.DIAMOND, 64)).getCount();
				} else {
					StoredItemStack got = te.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 64);
					have = got == null ? 0 : (int) got.getQuantity();
				}
				h.assertValueEqual(have + count(h, BOX, Items.DIAMOND) + droppedDiamonds(h), all, "diamonds held + in the box that is left + dropped");
			} catch (IllegalStateException e) {
				// Would end the test server; in a game it ends a click halfway through, or the server from a hopper
				h.fail("the network failed: " + e);
			}
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pushAfterConnectorThenBoxRemoved(GameTestHelper h) {
		secondConnectorRemoved(h, true, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullAfterConnectorThenBoxRemoved(GameTestHelper h) {
		secondConnectorRemoved(h, true, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pushAfterBoxThenConnectorRemoved(GameTestHelper h) {
		secondConnectorRemoved(h, false, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullAfterBoxThenConnectorRemoved(GameTestHelper h) {
		secondConnectorRemoved(h, false, false);
	}

	// ---- Double chests: one half changes, seen from either half ----

	/** What happens to one half. */
	private enum Change {
		/** Removed, the other half becomes a single chest. */
		REMOVED,
		/** Removed, the other half does not notice. */
		REMOVED_QUIETLY,
		/** Removed and put back: the half that stays has the same block entity and block state as before. */
		PUT_BACK,
		/** The same, the half that stays does not notice. */
		PUT_BACK_QUIETLY,
		/** A new block entity, nothing else changes. */
		NEW_BLOCK_ENTITY;

		void run(GameTestHelper h, BlockPos pos) {
			ServerLevel l = h.getLevel();
			BlockPos p = h.absolutePos(pos);
			BlockState state = l.getBlockState(p);
			if (this == NEW_BLOCK_ENTITY) {
				l.setBlockEntity(new ChestBlockEntity(p, state));
				return;
			}
			int flags = this == REMOVED_QUIETLY || this == PUT_BACK_QUIETLY ? QUIET : Block.UPDATE_ALL;
			l.setBlock(p, Blocks.AIR.defaultBlockState(), flags);
			if (this == PUT_BACK || this == PUT_BACK_QUIETLY)l.setBlock(p, state, flags);
		}
	}

	private interface HalfCheck {
		/**
		 * @param access the chest seen from one of its halves
		 * @param stays  the half that stays
		 * @param old    the block entity of the other half
		 * @param change removes that other half or puts another one there
		 */
		void run(IInventoryAccess access, BlockPos stays, Container old, Runnable change, String name);
	}

	/** Runs {@code check} in one tick for every change of either half, seen from either half, plain and filtered. */
	private static void forEveryHalf(GameTestHelper h, HalfCheck check) {
		for (Change c : Change.values()) {
			for (int i = 0; i < 8; i++) {
				BlockPos seen = (i & 1) == 0 ? BOX : BOX.east(), changed = (i & 2) == 0 ? BOX : BOX.east();
				boolean filtered = (i & 4) != 0;
				for (BlockPos p : new BlockPos[] {BOX, BOX.east()}) {
					if (h.getLevel().getBlockEntity(h.absolutePos(p)) instanceof Container old)old.clearContent();
					h.setBlock(p, Blocks.AIR);
				}
				doubleChest(h, BOX);
				BlockInventoryAccess block = new BlockInventoryAccess();
				block.onLoad(h.getLevel(), h.absolutePos(seen), Direction.SOUTH, () -> true);
				IInventoryAccess access = filtered ? new PlatformFilteredInventoryAccess(block, new IFilter.MultiFilter()) : block;
				String name = c + " " + (changed == BOX ? "left" : "right") + " half, seen from the " + (seen == BOX ? "left" : "right") + " half" + (filtered ? ", filtered" : "") + ": ";
				check.run(access, changed == BOX ? BOX.east() : BOX, container(h, changed), () -> c.run(h, changed), name);
			}
		}
		h.succeed();
	}

	/** Runs the change. Vanilla empties a removed chest, a mod may have copied its contents elsewhere instead. */
	private static void changeKeepingDiamonds(Container old, Runnable change) {
		old.clearContent();
		change.run();
		old.setItem(3, new ItemStack(Items.DIAMOND, 10));
	}

	private static InventorySlot diamondSlot(GameTestHelper h, IInventoryAccess access, Container old) {
		old.setItem(3, new ItemStack(Items.DIAMOND, 10));
		access.tracker().getChangeTracker(h.getLevel());
		InventorySlot slot = access.tracker().findSlot(s -> s.getStack().is(Items.DIAMOND), false);
		h.assertTrue(slot != null, "no diamond slot before the change");
		return slot;
	}

	/** Fills the half that stays, so an insertion goes into the other one. */
	private static InventorySlot freeSlot(GameTestHelper h, IInventoryAccess access, BlockPos stays) {
		for (int i = 0; i < 27; i++)container(h, stays).setItem(i, new ItemStack(Items.DIRT, 64));
		access.tracker().getChangeTracker(h.getLevel());
		InventorySlot slot = access.tracker().findSlotDest(new StoredItemStack(new ItemStack(Items.DIAMOND, 7)));
		h.assertTrue(slot != null, "no free slot before the change");
		return slot;
	}

	private static int diamondsInChest(GameTestHelper h) {
		int n = 0;
		for (BlockPos p : new BlockPos[] {BOX, BOX.east()})
			if (h.getLevel().getBlockEntity(h.absolutePos(p)) instanceof Container c)n += count(c, Items.DIAMOND);
		return n;
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		forEveryHalf(h, (access, stays, old, change, name) -> {
			diamondSlot(h, access, old);
			changeKeepingDiamonds(old, change);
			h.assertValueEqual(access.pullMatchingStack(new ItemStack(Items.DIAMOND), 64).getCount(), 0, name + "diamonds taken from the removed half");
			h.assertValueEqual(count(old, Items.DIAMOND), 10, name + "diamonds in the removed half");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		forEveryHalf(h, (access, stays, old, change, name) -> {
			freeSlot(h, access, stays);
			change.run();
			ItemStack rest = access.pushStack(new ItemStack(Items.DIAMOND, 7));
			h.assertValueEqual(count(old, Items.DIAMOND), 0, name + "diamonds in the removed half");
			h.assertValueEqual(rest.getCount() + diamondsInChest(h), 7, name + "diamonds that come back + in the chest");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		forEveryHalf(h, (access, stays, old, change, name) -> {
			InventorySlot slot = diamondSlot(h, access, old);
			changeKeepingDiamonds(old, change);
			h.assertValueEqual(slot.extract(4).getCount(), 0, name + "diamonds taken from the removed half");
			chest(h, TARGET);
			BlockInventoryAccess target = new BlockInventoryAccess();
			target.onLoad(h.getLevel(), h.absolutePos(TARGET), Direction.UP, () -> true);
			target.tracker().getChangeTracker(h.getLevel());
			InventorySlot dest = target.tracker().findSlotDest(new StoredItemStack(new ItemStack(Items.DIAMOND, 4)));
			List<ItemStack> rest = new ArrayList<>();
			h.assertValueEqual(slot.transferCount(4, dest, rest::add), 0, name + "diamonds reported as moved");
			h.assertTrue(!slot.transferTo(4, dest), name + "a move that did not happen was reported");
			h.assertValueEqual(count(h, TARGET, Items.DIAMOND) + rest.size(), 0, name + "diamonds moved out of the removed half");
			h.assertValueEqual(count(old, Items.DIAMOND), 10, name + "diamonds in the removed half");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		forEveryHalf(h, (access, stays, old, change, name) -> {
			InventorySlot dest = freeSlot(h, access, stays);
			chest(h, TARGET, new ItemStack(Items.DIAMOND, 5));
			BlockInventoryAccess source = new BlockInventoryAccess();
			source.onLoad(h.getLevel(), h.absolutePos(TARGET), Direction.UP, () -> true);
			source.tracker().getChangeTracker(h.getLevel());
			InventorySlot from = source.tracker().findSlot(s -> true, false);
			change.run();
			int inserted = 7 - dest.insert(new ItemStack(Items.DIAMOND, 7)).getCount();
			List<ItemStack> rest = new ArrayList<>();
			int moved = from.transferCount(5, dest, rest::add);
			h.assertValueEqual(count(old, Items.DIAMOND), 0, name + "diamonds in the removed half");
			h.assertValueEqual(diamondsInChest(h), inserted + moved, name + "diamonds in the chest, against what was reported");
			h.assertValueEqual(count(h, TARGET, Items.DIAMOND), 5 - moved, name + "diamonds left in the source");
			h.assertValueEqual(rest.size(), 0, name + "stacks left over");
		});
	}

	/** The same through a whole network. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void networkInsertAfterAHalfWasPutBack(GameTestHelper h) {
		doubleChest(h, BOX);
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		fill(h, BOX, new ItemStack(Items.EMERALD));
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.EMERALD), 1L, "network ready"))
		.thenExecute(() -> {
			for (BlockPos changed : new BlockPos[] {BOX, BOX.east()}) {
				BlockPos stays = changed == BOX ? BOX.east() : BOX;
				container(h, changed).clearContent();
				for (int i = 0; i < 27; i++)container(h, stays).setItem(i, new ItemStack(Items.DIRT, 64));
				te.pullStack(new StoredItemStack(new ItemStack(Items.EMERALD)), 1);// looks at every inventory
				Container old = container(h, changed);
				Change.PUT_BACK.run(h, changed);
				ItemStack rest = te.pushStack(new ItemStack(Items.DIAMOND, 7));
				h.assertValueEqual(count(old, Items.DIAMOND), 0, "diamonds in the removed half");
				h.assertValueEqual(rest.getCount() + diamondsInChest(h), 7, "diamonds that come back + in the chest");
			}
		})
		.thenSucceed();
	}

	// ---- The other way round: while nothing changes there is no change to report, and a kept slot stays good ----

	/** Some of these get a new wrapper on every lookup (Fabric: double chest, furnace, hopper, shulker box, dispenser). */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void unchangedBlocksKeepTheirSlots(GameTestHelper h) {
		ItemStack item = new ItemStack(Items.DIAMOND, 5);
		Block[] blocks = {Blocks.CHEST, Blocks.BARREL, Blocks.SHULKER_BOX, Blocks.DISPENSER, Blocks.HOPPER, Blocks.FURNACE};
		List<BlockPos> positions = new ArrayList<>();
		for (int i = 0; i < blocks.length; i++) {
			BlockPos p = new BlockPos(1 + i, 2, 2);
			h.setBlock(p, blocks[i]);
			container(h, p).setItem(blocks[i] == Blocks.FURNACE ? 2 : 0, item.copy());// the furnace's output
			positions.add(p);
		}
		BlockPos composter = new BlockPos(1, 2, 4);
		h.setBlock(composter, Blocks.COMPOSTER.defaultBlockState().setValue(ComposterBlock.LEVEL, 8));// gives bone meal
		positions.add(composter);
		BlockPos dc = new BlockPos(4, 2, 4);
		doubleChest(h, dc);
		container(h, dc.east()).setItem(3, item.copy());
		positions.add(dc);
		positions.add(dc.east());

		List<IInventoryAccess> accesses = new ArrayList<>();
		for (BlockPos p : positions) {
			for (boolean filtered : new boolean[] {false, true}) {
				BlockInventoryAccess block = new BlockInventoryAccess();
				block.onLoad(h.getLevel(), h.absolutePos(p), Direction.DOWN, () -> true);
				accesses.add(filtered ? new PlatformFilteredInventoryAccess(block, new IFilter.MultiFilter()) : block);
			}
		}
		long[] change = new long[accesses.size()];
		InventorySlot[] slots = new InventorySlot[change.length];
		h.startSequence()
		.thenExecute(() -> {
			for (int i = 0; i < slots.length; i++) {
				change[i] = accesses.get(i).tracker().getChangeTracker(h.getLevel());
				slots[i] = accesses.get(i).tracker().findSlot(s -> true, false);
				h.assertTrue(slots[i] != null, "no slot found in " + accesses.get(i));
			}
		})
		.thenExecuteFor(10, () -> {
			for (int i = 0; i < slots.length; i++) {
				h.assertValueEqual(accesses.get(i).tracker().getChangeTracker(h.getLevel()), change[i], "change of " + accesses.get(i));
				h.assertTrue(accesses.get(i).tracker().isCurrent(slots[i]), "the kept slot is not current: " + accesses.get(i));
			}
		})
		.thenExecute(() -> {
			for (int i = 0; i < slots.length; i++) {
				// Two accesses per composter, but it only holds one bone meal
				if (slots[i].getStack().is(Items.BONE_MEAL) || slots[i].getStack().isEmpty())continue;
				h.assertValueEqual(slots[i].extract(1).getCount(), 1, "taken with the kept slot of " + accesses.get(i));
			}
		})
		.thenSucceed();
	}

	// ---- A Keep Stock hopper waits with a slot, the network behind it was already scanned in this tick ----

	private static int cooldown(BasicInventoryHopperBlockEntity hopper) {
		try {
			var f = BasicInventoryHopperBlockEntity.class.getDeclaredField("cooldown");
			f.setAccessible(true);
			return f.getInt(hopper);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static void keepStockAfterScan(GameTestHelper h, Runnable change, Runnable check) {
		box(h, BOX, new ItemStack(Items.COBBLESTONE, 64));
		chest(h, TARGET, new ItemStack(Items.COBBLESTONE, 5));
		h.setBlock(CONNECTOR, Content.connector.get());
		h.setBlock(HOPPER, facing(Content.basicInvHopper.get(), Direction.EAST));
		place(h, HOPPER_CABLE, Content.invCable.get());
		BasicInventoryHopperBlockEntity hopper = h.getBlockEntity(HOPPER);
		hopper.setFilter(new ItemStack(Items.COBBLESTONE));
		hopper.setMode(HopperMode.KEEP_STOCK);
		hopper.setAmount(5);
		h.startSequence()
		.thenIdle(80)
		.thenWaitUntil(() -> {
			h.assertValueEqual(hopper.waiting, 2, "Keep Stock waits for the target, waiting");
			h.assertTrue(cooldown(hopper) == 1 || cooldown(hopper) == 2, "the hopper has not looked at the target in this tick");
		})
		.thenExecute(() -> {
			InventoryConnectorBlockEntity c = h.getBlockEntity(CONNECTOR);
			c.getMergedHandler().tracker().getChangeTracker(h.getLevel());
			change.run();
			container(h, TARGET).removeItem(0, 3);
			for (int i = 0; i < 60; i++)hopper.updateServer();
			h.assertTrue(hopper.waiting != 2 || count(h, TARGET, Items.COBBLESTONE) > 2, "the hopper did not try to move in this tick");
			check.run();
		})
		.thenIdle(60)
		.thenExecute(check)
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockSlotHoldsAnotherItemAfterTheScan(GameTestHelper h) {
		keepStockAfterScan(h, () -> container(h, BOX).setItem(0, new ItemStack(Items.DIAMOND, 64)), () -> {
			h.assertValueEqual(count(h, TARGET, Items.DIAMOND), 0, "diamonds in the target, the filter is cobblestone");
			h.assertValueEqual(count(h, BOX, Items.DIAMOND), 64, "diamonds in the box");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockSourceReplacedAfterTheScan(GameTestHelper h) {
		Container[] old = {null};
		keepStockAfterScan(h, () -> {
			old[0] = container(h, BOX);
			h.setBlock(BOX, Blocks.AIR);
			box(h, BOX, new ItemStack(Items.COBBLESTONE, 64));
		}, () -> {
			h.assertValueEqual(count(old[0], Items.COBBLESTONE), 64, "nothing may come out of the removed box");
			h.assertValueEqual(count(h, TARGET, Items.COBBLESTONE) + count(h, BOX, Items.COBBLESTONE), 66, "cobblestone in the target + in the new box");
		});
	}
}
