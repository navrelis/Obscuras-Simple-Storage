package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import com.obscura.storage.Content;
import com.obscura.storage.StorageMod;
import com.obscura.storage.block.entity.BasicInventoryHopperBlockEntity;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.HopperMode;

/**
 * A container that keeps its contents when it is removed (a shulker box: the dropped box has them, the removed block
 * entity still holds them too) must never be taken from or inserted into after it is gone. Loader independent except
 * for the class header.
 */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class RemovedBlockGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	// Export: shulker box above the hopper, hopper facing down into a cable -> connector -> chest
	private static final BlockPos SOURCE = new BlockPos(2, 4, 3);
	private static final BlockPos HOPPER = new BlockPos(2, 3, 3);
	private static final BlockPos CABLE = new BlockPos(2, 2, 3);
	private static final BlockPos NET_CONNECTOR = new BlockPos(3, 2, 3);
	private static final BlockPos NET_CHEST = new BlockPos(4, 2, 3);
	private static final BlockPos REDSTONE = new BlockPos(1, 3, 3);

	// Import: shulker box -> connector -> cable behind the hopper, hopper facing east into a chest
	private static final BlockPos IM_BOX = new BlockPos(1, 2, 3);
	private static final BlockPos IM_CONNECTOR = new BlockPos(2, 2, 3);
	private static final BlockPos IM_SECOND_CHEST = new BlockPos(2, 2, 2);
	private static final BlockPos IM_CABLE = new BlockPos(2, 3, 3);
	private static final BlockPos IM_HOPPER = new BlockPos(3, 3, 3);
	private static final BlockPos IM_TARGET = new BlockPos(4, 3, 3);

	// Terminal above a connector
	private static final BlockPos BOX = new BlockPos(1, 2, 2);
	private static final BlockPos CONNECTOR = new BlockPos(1, 2, 3);
	private static final BlockPos TERMINAL = new BlockPos(1, 3, 3);

	private static void box(GameTestHelper h, BlockPos pos, ItemStack... stacks) {
		h.setBlock(pos, Blocks.SHULKER_BOX);
		fill(h, pos, stacks);
	}

	/**
	 * Keep Stock waits with a full target, the box is replaced by one with the same contents ({@code ticksAway} ticks
	 * later, 0 = in the same tick), then the target runs low.
	 */
	private static void replacedBoxKeepStock(GameTestHelper h, BasicInventoryHopperBlockEntity hopper, BlockPos box, BlockPos target, int ticksAway) {
		hopper.setFilter(new ItemStack(Items.COBBLESTONE));
		hopper.setMode(HopperMode.KEEP_STOCK);
		hopper.setAmount(5);
		Container[] old = {null};
		h.startSequence()
		.thenIdle(80)
		.thenExecute(() -> {
			h.assertValueEqual(hopper.waiting, 2, "Keep Stock waits for the target, waiting");
			h.assertValueEqual(count(h, box, Items.COBBLESTONE), 64, "cobblestone in the box");
			old[0] = container(h, box);
			h.setBlock(box, Blocks.AIR);
			h.assertValueEqual(count(old[0], Items.COBBLESTONE), 64, "a removed box still holds its items");
			if (ticksAway == 0)box(h, box, new ItemStack(Items.COBBLESTONE, 64));
		})
		.thenIdle(Math.max(1, ticksAway))
		.thenExecute(() -> {
			if (ticksAway > 0)box(h, box, new ItemStack(Items.COBBLESTONE, 64));
			container(h, target).removeItem(0, 3);
		})
		.thenIdle(120)
		.thenExecute(() -> {
			h.assertValueEqual(count(old[0], Items.COBBLESTONE), 64, "nothing may come out of the removed box");
			h.assertValueEqual(count(h, target, Items.COBBLESTONE), 5, "the target is topped up");
			h.assertValueEqual(count(h, box, Items.COBBLESTONE), 61, "the new box gives the items (66 in total)");
		})
		.thenSucceed();
	}

	private static BasicInventoryHopperBlockEntity export(GameTestHelper h, ItemStack... network) {
		chest(h, NET_CHEST, network);
		h.setBlock(NET_CONNECTOR, Content.connector.get());
		box(h, SOURCE, new ItemStack(Items.COBBLESTONE, 64));
		h.setBlock(HOPPER, facing(Content.basicInvHopper.get(), Direction.DOWN));
		place(h, CABLE, Content.invCable.get());
		return h.getBlockEntity(HOPPER);
	}

	private static BasicInventoryHopperBlockEntity importFrom(GameTestHelper h, boolean second) {
		box(h, IM_BOX, new ItemStack(Items.COBBLESTONE, 64));
		if (second)chest(h, IM_SECOND_CHEST, new ItemStack(Items.DIRT));
		chest(h, IM_TARGET, new ItemStack(Items.COBBLESTONE, 5));
		h.setBlock(IM_CONNECTOR, Content.connector.get());
		h.setBlock(IM_HOPPER, facing(Content.basicInvHopper.get(), Direction.EAST));
		place(h, IM_CABLE, Content.invCable.get());
		return h.getBlockEntity(IM_HOPPER);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockBoxTakenAwayAndPutBack(GameTestHelper h) {
		replacedBoxKeepStock(h, export(h, new ItemStack(Items.COBBLESTONE, 5)), SOURCE, NET_CHEST, 30);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockBoxReplacedInOneTick(GameTestHelper h) {
		replacedBoxKeepStock(h, export(h, new ItemStack(Items.COBBLESTONE, 5)), SOURCE, NET_CHEST, 0);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockOneInventoryNetworkBoxReplaced(GameTestHelper h) {
		replacedBoxKeepStock(h, importFrom(h, false), IM_BOX, IM_TARGET, 0);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void keepStockLargerNetworkBoxReplaced(GameTestHelper h) {
		replacedBoxKeepStock(h, importFrom(h, true), IM_BOX, IM_TARGET, 0);
	}

	/** Two pulses around a replaced box: the second must use the new box. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void pulseAfterBoxReplaced(GameTestHelper h) {
		BasicInventoryHopperBlockEntity hopper = export(h);
		hopper.setFilter(new ItemStack(Items.COBBLESTONE));
		hopper.setMode(HopperMode.PULSE);
		hopper.setAmount(4);
		Container[] old = {null};
		h.startSequence()
		.thenIdle(40)
		.thenExecute(() -> h.setBlock(REDSTONE, Blocks.REDSTONE_BLOCK))
		.thenIdle(10)
		.thenExecute(() -> {
			h.assertValueEqual(count(h, SOURCE, Items.COBBLESTONE), 60, "left after the first pulse");
			h.setBlock(REDSTONE, Blocks.AIR);
			old[0] = container(h, SOURCE);
			h.setBlock(SOURCE, Blocks.AIR);
			box(h, SOURCE, new ItemStack(Items.COBBLESTONE, 60));
		})
		.thenIdle(10)
		.thenExecute(() -> h.setBlock(REDSTONE, Blocks.REDSTONE_BLOCK))
		.thenIdle(10)
		.thenExecute(() -> {
			h.assertValueEqual(count(old[0], Items.COBBLESTONE), 60, "nothing may come out of the removed box");
			h.assertValueEqual(count(h, SOURCE, Items.COBBLESTONE), 56, "the new box gives the items");
			h.assertValueEqual(count(h, NET_CHEST, Items.COBBLESTONE), 8, "cobblestone in the network");
		})
		.thenSucceed();
	}

	// ---- The terminal, in the tick the block was removed ----

	private static StorageTerminalBlockEntity terminalNetwork(GameTestHelper h) {
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		return terminal(h, TERMINAL);
	}

	/** The network looks at its inventories now, as on any tick where something asked. */
	private static void scanNow(GameTestHelper h) {
		InventoryConnectorBlockEntity c = h.getBlockEntity(CONNECTOR);
		c.getMergedHandler().tracker().getChangeTracker(h.getLevel());
	}

	/** Breaks the block like a player does: it drops, a shulker box with its contents. */
	private static void breakBlock(GameTestHelper h, BlockPos pos) {
		h.getLevel().destroyBlock(h.absolutePos(pos), true);
	}

	/** Every dropped {@code item} nearby, also inside dropped shulker boxes. */
	private static int dropped(GameTestHelper h, BlockPos near, Item item) {
		int n = 0;
		for (ItemEntity e : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(h.absolutePos(near)).inflate(4))) {
			if (e.getItem().is(item))n += e.getItem().getCount();
			n += e.getItem().getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).nonEmptyStream().filter(i -> i.is(item)).mapToInt(ItemStack::getCount).sum();
		}
		return n;
	}

	private static int take(StorageTerminalBlockEntity te) {
		StoredItemStack got = te.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 64);
		return got == null ? 0 : (int) got.getQuantity();
	}

	/**
	 * Break and take in one tick. Two packets in the gap between two ticks can't be sent from here, so the same
	 * methods are called directly in that order. All terminal clicks, crafting refill, recipe book and fill, Pick
	 * Block and restock take through StorageTerminalBlockEntity#pullStack.
	 */
	private static void takeAfterBreaking(GameTestHelper h, boolean keepLast) {
		box(h, BOX, new ItemStack(Items.DIAMOND, 10));
		if (keepLast)BlockFilter.getOrCreateFilterAt(h.getLevel(), h.absolutePos(BOX)).setKeepLast(true);
		StorageTerminalBlockEntity te = terminalNetwork(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), keepLast ? 9L : 10L, "network ready"))
		.thenExecute(() -> {
			scanNow(h);
			breakBlock(h, BOX);
			h.assertValueEqual(take(te) + dropped(h, BOX, Items.DIAMOND), 10, "diamonds taken + dropped (also in the dropped box)");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeInTheTickTheBoxWasBroken(GameTestHelper h) {
		takeAfterBreaking(h, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeThroughAFilterInTheTickTheBoxWasBroken(GameTestHelper h) {
		takeAfterBreaking(h, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeInTheTickTheBoxWasReplaced(GameTestHelper h) {
		box(h, BOX, new ItemStack(Items.DIAMOND, 10));
		StorageTerminalBlockEntity te = terminalNetwork(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready"))
		.thenExecute(() -> {
			scanNow(h);
			breakBlock(h, BOX);
			box(h, BOX, new ItemStack(Items.DIAMOND, 10));
			int all = take(te) + count(h, BOX, Items.DIAMOND) + dropped(h, BOX, Items.DIAMOND);
			h.assertValueEqual(all, 20, "diamonds taken + in the new box + in the dropped box");
		})
		.thenSucceed();
	}

	/** All inserts of a terminal (clicks, shift-click, put back) go through StorageTerminalBlockEntity#pushStack. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertInTheTickTheBoxWasBroken(GameTestHelper h) {
		box(h, BOX, new ItemStack(Items.DIAMOND, 10));
		StorageTerminalBlockEntity te = terminalNetwork(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIAMOND), 10L, "network ready"))
		.thenExecute(() -> {
			scanNow(h);
			breakBlock(h, BOX);
			int rest = te.pushStack(new ItemStack(Items.DIAMOND, 7)).getCount();
			h.assertValueEqual(rest + dropped(h, BOX, Items.DIAMOND), 17, "diamonds that come back + in the dropped box");
		})
		.thenSucceed();
	}

	// ---- The hopper, several of its ticks in the one game tick the block was removed in ----

	private static void run(BasicInventoryHopperBlockEntity hopper) {
		for (int i = 0; i < 60; i++)hopper.updateServer();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void hopperInTheTickItsSourceWasBroken(GameTestHelper h) {
		BasicInventoryHopperBlockEntity hopper = importFrom(h, false);
		hopper.setFilter(new ItemStack(Items.COBBLESTONE));
		h.startSequence()
		.thenWaitUntil(() -> h.assertTrue(count(h, IM_TARGET, Items.COBBLESTONE) > 5, "the hopper moves"))
		.thenExecute(() -> {
			run(hopper);
			breakBlock(h, IM_BOX);
			run(hopper);
			h.assertValueEqual(count(h, IM_TARGET, Items.COBBLESTONE) + dropped(h, IM_BOX, Items.COBBLESTONE), 69, "cobblestone in the target + in the dropped box");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void pulseInTheTickItsSourceWasBroken(GameTestHelper h) {
		BasicInventoryHopperBlockEntity hopper = importFrom(h, false);
		hopper.setFilter(new ItemStack(Items.COBBLESTONE));
		hopper.setMode(HopperMode.PULSE);
		hopper.setAmount(4);
		h.startSequence()
		.thenIdle(40)
		.thenExecute(() -> {
			hopper.onRedstoneUpdate(true);
			hopper.updateServer();
			h.assertValueEqual(count(h, IM_TARGET, Items.COBBLESTONE), 9, "cobblestone in the target after the first pulse");
			breakBlock(h, IM_BOX);
			hopper.onRedstoneUpdate(false);
			hopper.onRedstoneUpdate(true);
			hopper.updateServer();
			h.assertValueEqual(count(h, IM_TARGET, Items.COBBLESTONE) + dropped(h, IM_BOX, Items.COBBLESTONE), 69, "cobblestone in the target + in the dropped box");
		})
		.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void hopperInTheTickItsTargetWasBroken(GameTestHelper h) {
		box(h, NET_CHEST);
		h.setBlock(NET_CONNECTOR, Content.connector.get());
		chest(h, SOURCE, new ItemStack(Items.COBBLESTONE, 64));
		h.setBlock(HOPPER, facing(Content.basicInvHopper.get(), Direction.DOWN));
		place(h, CABLE, Content.invCable.get());
		BasicInventoryHopperBlockEntity hopper = h.getBlockEntity(HOPPER);
		h.startSequence()
		.thenWaitUntil(() -> h.assertTrue(count(h, NET_CHEST, Items.COBBLESTONE) > 0, "the hopper moves"))
		.thenExecute(() -> {
			run(hopper);
			breakBlock(h, NET_CHEST);
			run(hopper);
			h.assertValueEqual(count(h, SOURCE, Items.COBBLESTONE) + dropped(h, NET_CHEST, Items.COBBLESTONE), 64, "cobblestone in the source + in the dropped box");
		})
		.thenSucceed();
	}

	/** The other half of a double chest is gone: the connector's half is still there, but it is a single chest now. */
	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertInTheTickHalfTheDoubleChestWasRemoved(GameTestHelper h) {
		doubleChest(h, BOX);
		for (int i = 0; i < 27; i++)container(h, BOX).setItem(i, new ItemStack(Items.DIRT, 64));
		StorageTerminalBlockEntity te = terminalNetwork(h);
		h.startSequence()
		.thenWaitUntil(() -> h.assertValueEqual(terminalCount(te, Items.DIRT), 27 * 64L, "network ready"))
		.thenExecute(() -> {
			scanNow(h);
			h.setBlock(BOX.east(), Blocks.AIR);
			ItemStack rest = te.pushStack(new ItemStack(Items.DIAMOND, 7));
			h.assertValueEqual(rest.getCount() + count(h, BOX, Items.DIAMOND), 7, "diamonds that come back + in the half that is left");
		})
		.thenSucceed();
	}
}
