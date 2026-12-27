package com.obscura.storage.gametest;

import java.util.ArrayList;
import com.obscura.storage.block.entity.InventoryCableConnectorBlockEntity;
import static com.obscura.storage.gametest.GameTestUtil.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import com.obscura.storage.Content;
import com.obscura.storage.block.FramedInventoryCableBlock;
import com.obscura.storage.block.InventoryCableBlock;
import com.obscura.storage.block.InventoryCableConnectorBlock;
import com.obscura.storage.block.entity.ExporterBlockEntity;
import com.obscura.storage.block.entity.IInventoryConnector;
import com.obscura.storage.block.entity.InventoryConnectorBlockEntity;
import com.obscura.storage.block.entity.InventoryInterfaceBlockEntity;
import com.obscura.storage.block.entity.StorageTerminalBlockEntity;
import com.obscura.storage.doctor.DoctorScan;
import com.obscura.storage.doctor.NetworkReport;
import com.obscura.storage.inventory.BlockFilter;
import com.obscura.storage.inventory.IInventoryAccess;
import com.obscura.storage.inventory.InventoryCableNetwork;
import com.obscura.storage.inventory.StoredItemStack;
import com.obscura.storage.util.ItemLocator;
import com.obscura.storage.util.Priority;

/** Storage network, terminal, cables, filters and the Item Locator search, in a real world. */
public final class NetworkChecks {
	private NetworkChecks() {}

	// Connector with a single chest west of it, a double chest south of it and a terminal on top
	static final BlockPos CONNECTOR = new BlockPos(3, 2, 3);

	static final BlockPos SINGLE = new BlockPos(2, 2, 3);

	static final BlockPos DOUBLE_LEFT = new BlockPos(3, 2, 4);

	static final BlockPos DOUBLE_RIGHT = new BlockPos(4, 2, 4);

	static final BlockPos TERMINAL = new BlockPos(3, 3, 3);

	/** 10 iron + 5 cobblestone in the single chest, 20 + 30 iron in the two halves of the double chest. */
	static void buildBasicNetwork(GameTestHelper h) {
		chest(h, SINGLE, new ItemStack(Items.IRON_INGOT, 10), new ItemStack(Items.COBBLESTONE, 5));
		doubleChest(h, DOUBLE_LEFT);
		fill(h, DOUBLE_LEFT, new ItemStack(Items.IRON_INGOT, 20));
		fill(h, DOUBLE_RIGHT, new ItemStack(Items.IRON_INGOT, 30));
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
	}

	/** Ground truth: iron directly in the three chest blocks. */
	static int ironInChests(GameTestHelper h) {
		return count(h, SINGLE, Items.IRON_INGOT) + count(h, DOUBLE_LEFT, Items.IRON_INGOT) + count(h, DOUBLE_RIGHT, Items.IRON_INGOT);
	}

	public static void terminalCountsDoubleChestOnce(GameTestHelper h) {
		buildBasicNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.succeedWhen(() -> {
			long iron = terminalCount(te, Items.IRON_INGOT);
			assertValueEqual(h, iron, 60L, "terminal iron (10 single + 50 double chest, double chest counted once)");
			assertValueEqual(h, terminalCount(te, Items.COBBLESTONE), 5L, "terminal cobblestone");
			// 27 + 54 slots: the double chest's 54 slots are counted once, not once per half
			assertValueEqual(h, te.getSlotCount(), 81, "terminal slot count");
		});
	}

	public static void terminalPullPushConservesItems(GameTestHelper h) {
		buildBasicNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		StoredItemStack[] held = new StoredItemStack[1];
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 60L, "network ready"))
		.thenExecute(() -> {
			held[0] = te.pullStack(new StoredItemStack(new ItemStack(Items.IRON_INGOT)), 25);
			assertTrue(h, held[0] != null, "pull returned nothing");
			assertValueEqual(h, held[0].getQuantity(), 25L, "pulled amount");
			assertValueEqual(h, ironInChests(h) + (int) held[0].getQuantity(), 60, "iron in chests + pulled");
			StoredItemStack rest = te.pushStack(held[0]);
			assertTrue(h, rest == null, "push back left a remainder: " + (rest == null ? 0 : rest.getQuantity()));
			assertValueEqual(h, ironInChests(h), 60, "iron after push back");

			// Asking for more than the network has returns exactly what is there
			held[0] = te.pullStack(new StoredItemStack(new ItemStack(Items.IRON_INGOT)), 1000);
			assertTrue(h, held[0] != null, "second pull returned nothing");
			assertValueEqual(h, held[0].getQuantity(), 60L, "pull of everything");
			assertValueEqual(h, ironInChests(h), 0, "chests after pulling everything");
			rest = te.pushStack(held[0]);
			assertTrue(h, rest == null, "second push back left a remainder");
			assertValueEqual(h, ironInChests(h), 60, "iron after second push back");

			// A new item goes in without loss; 200 gold needs several slots and several chests
			StoredItemStack gold = new StoredItemStack(new ItemStack(Items.GOLD_INGOT), 200);
			rest = te.pushStack(gold);
			assertTrue(h, rest == null, "gold push left a remainder");
			int goldInChests = count(h, SINGLE, Items.GOLD_INGOT) + count(h, DOUBLE_LEFT, Items.GOLD_INGOT) + count(h, DOUBLE_RIGHT, Items.GOLD_INGOT);
			assertValueEqual(h, goldInChests, 200, "gold in chests");
		})
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 200L, "terminal gold");
			assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 60L, "terminal iron");
		})
		.thenSucceed();
	}

	// Connector at (1,2,3) with a terminal on top, cables (2..4,2,3), cable connector (5,2,3) facing a chest at (6,2,3)
	static final BlockPos C_CONNECTOR = new BlockPos(1, 2, 3);

	static final BlockPos C_TERMINAL = new BlockPos(1, 3, 3);

	static final BlockPos C_LOCAL_CHEST = new BlockPos(1, 2, 2);

	static final BlockPos C_MID_CABLE = new BlockPos(3, 2, 3);

	static final BlockPos C_CABLE_CONNECTOR = new BlockPos(5, 2, 3);

	static final BlockPos C_REMOTE_CHEST = new BlockPos(6, 2, 3);

	static void buildCableNetwork(GameTestHelper h, boolean localChest, boolean remoteChest) {
		if (localChest)chest(h, C_LOCAL_CHEST, new ItemStack(Items.GOLD_INGOT, 7));
		if (remoteChest)chest(h, C_REMOTE_CHEST, new ItemStack(Items.DIAMOND, 11), new ItemStack(Items.EMERALD, 3));
		h.setBlock(C_CONNECTOR, Content.connector.get());
		terminalAbove(h, C_TERMINAL);
		h.setBlock(C_CABLE_CONNECTOR, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.EAST));
		for (int x = 2; x <= 4; x++)place(h, new BlockPos(x, 2, 3), Content.invCable.get());
		refreshShape(h, C_CABLE_CONNECTOR);
	}

	public static void cableShapeIsCoreAndArms(GameTestHelper h) {
		BlockPos pos = h.absolutePos(CONNECTOR);
		AABB core = new AABB(5 / 16d, 5 / 16d, 5 / 16d, 11 / 16d, 11 / 16d, 11 / 16d);
		AABB full = new AABB(0, 0, 0, 1, 1, 1);
		for (boolean water : new boolean[] {false, true}) {
			for (boolean arms : new boolean[] {false, true}) {
				BlockState cable = Content.invCable.get().defaultBlockState().setValue(InventoryCableBlock.WATERLOGGED, water);
				BlockState framed = Content.invCableFramed.get().defaultBlockState().setValue(FramedInventoryCableBlock.WATERLOGGED, water);
				for (Direction d : Direction.values()) {
					cable = cable.setValue(InventoryCableBlock.DIR_TO_PROPERTY[d.ordinal()], arms);
					framed = framed.setValue(InventoryCableBlock.DIR_TO_PROPERTY[d.ordinal()], arms);
				}
				assertShape(h, cable.getShape(h.getLevel(), pos), arms ? full : core, "cable " + cable);
				assertShape(h, Content.invCableFramed.get().getHighlightShape(framed, h.getLevel(), pos), arms ? full : core, "highlight " + framed);
			}
		}
		h.succeed();
	}

	private static void assertShape(GameTestHelper h, VoxelShape shape, AABB bounds, String what) {
		assertTrue(h, shape != null && shape.bounds().equals(bounds), what + ": " + (shape == null ? null : shape.bounds()));
	}

	public static void cableNetworkBreakAndRestore(GameTestHelper h) {
		buildCableNetwork(h, true, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "remote chest visible through cables");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "local chest visible");
		})
		// Break the middle cable (plain block removal, as a piston or explosion would do)
		.thenExecute(() -> h.setBlock(C_MID_CABLE, Blocks.AIR))
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "remote chest must disappear after the cable broke");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "local chest stays");
		})
		.thenExecute(() -> place(h, C_MID_CABLE, Content.invCable.get()))
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "remote chest visible again after replacing the cable"))
		.thenSucceed();
	}

	/** Filter at the cable connector, set up the way the Inventory Configurator does it. */
	static void filterCableConnector(GameTestHelper h, ItemStack filter) {
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(C_CABLE_CONNECTOR));
		assertTrue(h, f != null, "no block filter could be created at the cable connector");
		f.filter.setItem(0, filter);
	}

	public static void filteredCableConnectorOnlyAllowsFilteredItems(GameTestHelper h) {
		// The filtered chest is the only storage on the network
		buildCableNetwork(h, false, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		filterCableConnector(h, itemFilter(Items.DIAMOND));
		h.startSequence()
		// The filter is set on the tick the connector is placed, so the unfiltered view may show briefly
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "allowed item visible");
			assertValueEqual(h, terminalCount(te, Items.EMERALD), 0L, "filtered-out item must not be visible");
		})
		.thenExecute(() -> {
			StoredItemStack rest = te.pushStack(new StoredItemStack(new ItemStack(Items.EMERALD), 4));
			assertTrue(h, rest != null && rest.getQuantity() == 4, "filtered-out item must not be insertable, remainder " + (rest == null ? 0 : rest.getQuantity()));
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.EMERALD), 3, "emeralds in the chest");
			rest = te.pushStack(new StoredItemStack(new ItemStack(Items.DIAMOND), 4));
			assertTrue(h, rest == null, "allowed item must be insertable");
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.DIAMOND), 15, "diamonds in the chest");
			StoredItemStack pulled = te.pullStack(new StoredItemStack(new ItemStack(Items.EMERALD)), 64);
			assertTrue(h, pulled == null, "filtered-out item must not be extractable");
		})
		.thenSucceed();
	}

	public static void filteredCableConnectorSeesChestPlacedLater(GameTestHelper h) {
		// Regression A4: a filtered cable connector facing air, a chest is placed afterwards
		buildCableNetwork(h, true, false);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		filterCableConnector(h, itemFilter(Items.DIAMOND));
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "network ready"))
		.thenIdle(20)
		.thenExecute(() -> chest(h, C_REMOTE_CHEST, new ItemStack(Items.DIAMOND, 11), new ItemStack(Items.EMERALD, 3)))
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "chest placed behind the filtered connector must appear"))
		.thenExecute(() -> assertValueEqual(h, terminalCount(te, Items.EMERALD), 0L, "filter still applies"))
		.thenSucceed();
	}

	/** Filter on a block, set up the way the Inventory Configurator does it (right click creates the block filter). */
	static BlockFilter blockFilter(GameTestHelper h, BlockPos rel, ItemStack filter) {
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(rel));
		assertTrue(h, f != null, "no block filter could be created at " + rel);
		f.filter.setItem(0, filter);
		return f;
	}

	public static void blockFilterOnChestAndBarrelNextToConnector(GameTestHelper h) {
		// Configurator filters on a vanilla chest and a vanilla barrel right next to the connector
		BlockPos barrel = new BlockPos(3, 2, 2);
		chest(h, SINGLE, new ItemStack(Items.DIAMOND, 11), new ItemStack(Items.EMERALD, 3));
		h.setBlock(barrel, Blocks.BARREL);
		fill(h, barrel, new ItemStack(Items.DIAMOND, 5), new ItemStack(Items.EMERALD, 2));
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		assertTrue(h, !blockEntity(h, SINGLE).saveWithFullMetadata(h.getLevel().registryAccess()).contains(GameTestUtil.FILTER_TAG), "an unfiltered chest must not save any component data");
		blockFilter(h, SINGLE, itemFilter(Items.DIAMOND));
		blockFilter(h, barrel, itemFilter(Items.EMERALD));
		assertTrue(h, blockEntity(h, SINGLE).saveWithFullMetadata(h.getLevel().registryAccess()).contains(GameTestUtil.FILTER_TAG), "the chest's filter must be saved");
		h.startSequence()
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "chest allows diamond only");
			assertValueEqual(h, terminalCount(te, Items.EMERALD), 2L, "barrel allows emerald only");
		})
		.thenExecute(() -> {
			StoredItemStack rest = te.pushStack(new StoredItemStack(new ItemStack(Items.EMERALD), 4));
			assertTrue(h, rest == null, "emerald must fit");
			assertValueEqual(h, count(h, SINGLE, Items.EMERALD), 3, "emeralds in the chest: filtered out there");
			assertValueEqual(h, count(h, barrel, Items.EMERALD), 6, "emeralds in the barrel");
		})
		.thenSucceed();
	}

	public static void blockFilterOnChestBehindCableConnector(GameTestHelper h) {
		// The filter is on the remote chest itself, the cable connector has none
		buildCableNetwork(h, true, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		blockFilter(h, C_REMOTE_CHEST, itemFilter(Items.EMERALD));
		h.startSequence()
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.EMERALD), 3L, "allowed item visible");
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "filtered-out item must not be visible");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "unfiltered local chest visible");
		})
		.thenExecute(() -> {
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.DIAMOND), 4)) == null, "diamonds must still fit in the local chest");
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.DIAMOND), 11, "a filtered-out item must not be insertable behind the filtered chest");
			assertValueEqual(h, count(h, C_LOCAL_CHEST, Items.DIAMOND), 4, "diamonds went to the local chest");
			te.pullStack(new StoredItemStack(new ItemStack(Items.DIAMOND)), 64);
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.DIAMOND), 11, "a filtered-out item must not be extractable");
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.EMERALD), 4)) == null, "allowed item must be insertable");
		})
		.thenSucceed();
	}

	public static void cableConnectorAndTargetFiltersBothApply(GameTestHelper h) {
		// Connector allows diamond + emerald, the chest behind it allows emerald + gold: an item has to pass both
		buildCableNetwork(h, false, true);
		fill(h, C_REMOTE_CHEST, new ItemStack(Items.DIAMOND, 11), new ItemStack(Items.EMERALD, 3), new ItemStack(Items.GOLD_INGOT, 5));
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		blockFilter(h, C_CABLE_CONNECTOR, itemFilter(Items.DIAMOND, Items.EMERALD));
		blockFilter(h, C_REMOTE_CHEST, itemFilter(Items.EMERALD, Items.GOLD_INGOT));
		h.startSequence()
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.EMERALD), 3L, "passes both filters");
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "blocked by the chest's filter");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 0L, "blocked by the connector's filter");
		})
		.thenSucceed();
	}

	public static void targetFilterPriorityAndSkip(GameTestHelper h) {
		buildCableNetwork(h, true, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		BlockFilter f = blockFilter(h, C_REMOTE_CHEST, ItemStack.EMPTY);
		f.setPriority(Priority.HIGHEST);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "network ready"))
		.thenIdle(10)
		.thenExecute(() -> {
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.COBBLESTONE), 10)) == null, "push cobblestone");
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.COBBLESTONE), 10, "highest priority on the target: new items go into it");
			f.setPriority(Priority.LOWEST);
		})
		.thenIdle(30)
		.thenExecute(() -> {
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.STONE), 10)) == null, "push stone");
			assertValueEqual(h, count(h, C_LOCAL_CHEST, Items.STONE), 10, "lowest priority on the target: new items go to the local chest");
			f.setSkip(true);
		})
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "skip on the target: it is left out");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "local chest stays");
		})
		.thenSucceed();
	}

	public static void cableConnectorFilterPriorityAndSkip(GameTestHelper h) {
		buildCableNetwork(h, true, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		// A filter without a filter item allows everything: only its priority and skip settings matter here
		BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(C_CABLE_CONNECTOR));
		assertTrue(h, f != null, "no block filter at the cable connector");
		f.setPriority(Priority.HIGHEST);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "network ready"))
		.thenIdle(10)
		.thenExecute(() -> {
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.COBBLESTONE), 10)) == null, "push cobblestone");
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.COBBLESTONE), 10, "highest priority: new items go to the chest behind the cable connector");
			assertValueEqual(h, count(h, C_LOCAL_CHEST, Items.COBBLESTONE), 0, "cobblestone in the local chest");
			f.setPriority(Priority.LOWEST);
		})
		.thenIdle(30)
		.thenExecute(() -> {
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.STONE), 10)) == null, "push stone");
			assertValueEqual(h, count(h, C_LOCAL_CHEST, Items.STONE), 10, "lowest priority: new items go to the local chest");
			assertValueEqual(h, count(h, C_REMOTE_CHEST, Items.STONE), 0, "stone in the remote chest");
			f.setSkip(true);
		})
		.thenWaitUntil(() -> {
			assertValueEqual(h, terminalCount(te, Items.DIAMOND), 0L, "skip: the chest behind the cable connector is left out");
			assertValueEqual(h, terminalCount(te, Items.GOLD_INGOT), 7L, "local chest stays");
		})
		.thenSucceed();
	}

	public static void itemLocatorFindsInventories(GameTestHelper h) {
		buildBasicNetwork(h);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 60L, "network ready"))
		.thenExecute(() -> {
			InventoryConnectorBlockEntity conn = blockEntity(h, CONNECTOR);
			Level level = h.getLevel();
			ItemLocator.SearchResult iron = ItemLocator.collect(conn.getMergedHandler(), new StoredItemStack(new ItemStack(Items.IRON_INGOT), 1), level, ItemLocator::locateBlock);
			List<BlockPos> ironPos = iron.located().stream().map(ItemLocator.Location::pos).toList();
			assertValueEqual(h, iron.unknown(), 0, "inventories without a position");
			assertValueEqual(h, ironPos.size(), 2, "iron locations (single chest + double chest once): " + ironPos);
			assertTrue(h, ironPos.contains(h.absolutePos(SINGLE)), "single chest not located: " + ironPos);
			boolean left = ironPos.contains(h.absolutePos(DOUBLE_LEFT)), right = ironPos.contains(h.absolutePos(DOUBLE_RIGHT));
			assertTrue(h, left ^ right, "double chest must be located exactly once: " + ironPos);

			ItemLocator.SearchResult cobble = ItemLocator.collect(conn.getMergedHandler(), new StoredItemStack(new ItemStack(Items.COBBLESTONE), 1), level, ItemLocator::locateBlock);
			assertValueEqual(h, cobble.located().stream().map(ItemLocator.Location::pos).toList(), List.of(h.absolutePos(SINGLE)), "cobblestone locations");

			ItemLocator.SearchResult none = ItemLocator.collect(conn.getMergedHandler(), new StoredItemStack(new ItemStack(Items.DIAMOND), 1), level, ItemLocator::locateBlock);
			assertValueEqual(h, none.located().size() + none.unknown(), 0, "diamond locations");

			ItemLocator.Selection sel = ItemLocator.select(iron.located(), level.dimension(), h.absolutePos(TERMINAL), ItemLocator.MAX_POSITIONS);
			assertValueEqual(h, sel.inDimension(), 2, "selection in dimension");
			assertValueEqual(h, sel.otherDimensions(), 0, "selection other dimensions");
		})
		.thenSucceed();
	}

	public static void itemLocatorFollowsCables(GameTestHelper h) {
		buildCableNetwork(h, true, true);
		StorageTerminalBlockEntity te = terminal(h, C_TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.DIAMOND), 11L, "network ready"))
		.thenExecute(() -> {
			InventoryConnectorBlockEntity conn = blockEntity(h, C_CONNECTOR);
			ItemLocator.SearchResult res = ItemLocator.collect(conn.getMergedHandler(), new StoredItemStack(new ItemStack(Items.DIAMOND), 1), h.getLevel(), ItemLocator::locateBlock);
			assertValueEqual(h, res.located().stream().map(ItemLocator.Location::pos).toList(), List.of(h.absolutePos(C_REMOTE_CHEST)), "diamond locations");
			assertValueEqual(h, res.unknown(), 0, "unknown");
		})
		.thenSucceed();
	}

	// ---- Machines are not storage (#simple_storage_remastered:not_storage) ----
	// Connector with a chest west of it, a furnace (coal in its fuel slot) east of it and a terminal on top
	static final BlockPos M_FURNACE = new BlockPos(4, 2, 3);

	public static void furnaceNextToConnectorIsNotStorage(GameTestHelper h) {
		chest(h, SINGLE, new ItemStack(Items.IRON_INGOT, 10));
		h.setBlock(M_FURNACE, Blocks.FURNACE.defaultBlockState());
		container(h, M_FURNACE).setItem(1, new ItemStack(Items.COAL, 8));
		h.setBlock(CONNECTOR, Content.connector.get());
		terminalAbove(h, TERMINAL);
		StorageTerminalBlockEntity te = terminal(h, TERMINAL);
		h.startSequence()
		.thenWaitUntil(() -> assertValueEqual(h, terminalCount(te, Items.IRON_INGOT), 10L, "network ready"))
		.thenExecute(() -> {
			assertValueEqual(h, terminalCount(te, Items.COAL), 0L, "the furnace's coal is not in the terminal");
			assertValueEqual(h, te.getSlotCount(), 27, "only the chest's 27 slots");
			assertValueEqual(h, DoctorScan.blacklistReason(h.getBlockState(M_FURNACE)), NetworkReport.Reasons.NOT_STORAGE, "Doctor reason for the furnace");
			// Pulling coal never takes it out of the furnace
			StoredItemStack pulled = te.pullStack(new StoredItemStack(new ItemStack(Items.COAL)), 64);
			assertTrue(h, pulled == null || pulled.getQuantity() == 0, "coal pulled out of the furnace");
			// Fuel and smeltables go into the chest, never into the furnace
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.COAL), 32)) == null, "coal push left a remainder");
			assertTrue(h, te.pushStack(new StoredItemStack(new ItemStack(Items.RAW_IRON), 16)) == null, "raw iron push left a remainder");
			assertValueEqual(h, count(h, SINGLE, Items.COAL), 32, "coal in the chest");
			assertValueEqual(h, count(h, SINGLE, Items.RAW_IRON), 16, "raw iron in the chest");
			assertValueEqual(h, count(h, M_FURNACE, Items.COAL), 8, "furnace fuel untouched");
			assertValueEqual(h, count(h, M_FURNACE, Items.RAW_IRON), 0, "nothing smeltable put into the furnace");
		})
		.thenSucceed();
	}

	/** The Exporter acts on the block in front of it, so a furnace (not storage for the connector) still gets fuel. */
	public static void exporterStillFillsFurnaceFuel(GameTestHelper h) {
		// Connector (1,2,3) with a coal chest north of it, a cable to an Exporter (3,2,3) facing east into a furnace (4,2,3)
		BlockPos connector = new BlockPos(1, 2, 3), coalChest = new BlockPos(1, 2, 2), exporter = new BlockPos(3, 2, 3);
		chest(h, coalChest, new ItemStack(Items.COAL, 16));
		h.setBlock(connector, Content.connector.get());
		h.setBlock(M_FURNACE, Blocks.FURNACE.defaultBlockState());
		h.setBlock(exporter, facing(Content.exporter.get(), Direction.EAST));
		ExporterBlockEntity x = blockEntity(h, exporter);
		x.setFilterStack(0, new ItemStack(Items.COAL));
		place(h, new BlockPos(2, 2, 3), Content.invCable.get());
		h.onEachTick(() -> assertValueEqual(h, count(h, coalChest, Items.COAL) + count(h, M_FURNACE, Items.COAL), 16, "conservation"));
		h.succeedWhen(() -> assertTrue(h, container(h, M_FURNACE).getItem(1).is(Items.COAL), "coal in the furnace's fuel slot"));
	}

	// Filtered cable connector facing the Interface of its own network

	public static void filteredCableConnectorOnOwnNetworkHigh(GameTestHelper h) {
		filteredCableConnectorOnOwnNetwork(h, Priority.HIGH);
	}

	public static void filteredCableConnectorOnOwnNetworkNormal(GameTestHelper h) {
		filteredCableConnectorOnOwnNetwork(h, Priority.NORMAL);
	}

	public static void cableConnectorOnOwnNetworkUnfiltered(GameTestHelper h) {
		filteredCableConnectorOnOwnNetwork(h, null);
	}

	// The scan reaches the Interface first, which offers the cable connector the side it does not connect on

	public static void cableConnectorReachedFromClosedSideFirst(GameTestHelper h) {
		filteredCableConnectorOnOwnNetwork(h, null, true);
	}

	/** Cables from (3,2,3) round to the south side of a cable connector at (4,2,4): longer than the way to the Interface. */
	private static final List<BlockPos> LONG_WAY = List.of(new BlockPos(2, 2, 4), new BlockPos(2, 2, 5), new BlockPos(3, 2, 5), new BlockPos(4, 2, 5));

	public static void cableScanSameFromEveryStart(GameTestHelper h) {
		BlockPos connector = new BlockPos(1, 2, 3), face = new BlockPos(4, 2, 3), cable = new BlockPos(4, 2, 4);
		h.setBlock(connector, Content.connector.get());
		for (BlockPos p : List.of(new BlockPos(2, 2, 3), new BlockPos(3, 2, 3)))place(h, p, Content.invCable.get());
		for (BlockPos p : LONG_WAY)place(h, p, Content.invCable.get());
		place(h, face, Content.invInterface.get());
		h.setBlock(cable, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.NORTH));
		refreshShape(h, cable);
		h.startSequence()
		.thenIdle(5)
		.thenExecute(() -> {
			Set<BlockPos> all = Set.of(h.absolutePos(connector), h.absolutePos(face), h.absolutePos(cable));
			// A fresh graph per start, so nothing comes out of the cache
			for (BlockPos start : List.of(connector, face, cable, new BlockPos(4, 2, 5))) {
				Set<BlockPos> found = new HashSet<>(new InventoryCableNetwork(h.getLevel()).getNetworkNodes(h.absolutePos(start)));
				h.assertValueEqual(found, all, "nodes from " + start);
			}
			InventoryConnectorBlockEntity con = h.getBlockEntity(connector, InventoryConnectorBlockEntity.class);
			h.assertValueEqual(DoctorScan.full(con, h.getLevel().getServer()).details().cableConnectors(), 1, "cable connectors the Doctor counts");
		})
		.thenSucceed();
	}

	/** {@code priority} null: no filter at the cable connector. */
	static void filteredCableConnectorOnOwnNetwork(GameTestHelper h, Priority priority) {
		filteredCableConnectorOnOwnNetwork(h, priority, false);
	}

	/**
	 * {@code closedFirst}: the cable connector sits beside the Interface, so the scan meets the side it
	 * faces first. Otherwise the cables reach it first.
	 */
	static void filteredCableConnectorOnOwnNetwork(GameTestHelper h, Priority priority, boolean closedFirst) {
		BlockPos connector = new BlockPos(1, 2, 3), face = closedFirst ? new BlockPos(4, 2, 3) : new BlockPos(4, 2, 5), cable = new BlockPos(4, 2, 4);
		List<Item> items = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND);
		List<BlockPos> chests = List.of(connector.north(), connector.south(), connector.below());
		for (int i = 0; i < 3; i++)chest(h, chests.get(i), new ItemStack(items.get(i), 5));
		h.setBlock(connector, Content.connector.get());
		terminalAbove(h, connector.above());
		for (int x = 2; x <= (closedFirst ? 3 : 5); x++)place(h, new BlockPos(x, 2, 3), Content.invCable.get());
		// The cable run is shorter to the cable connector than to the Interface, so the Connector's network
		// scan reaches it over the cables first (from the side it faces it does not connect)
		for (BlockPos p : closedFirst ? LONG_WAY : List.of(new BlockPos(5, 2, 4), new BlockPos(5, 2, 5)))place(h, p, Content.invCable.get());
		place(h, face, Content.invInterface.get());
		h.setBlock(cable, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, closedFirst ? Direction.NORTH : Direction.SOUTH));
		refreshShape(h, cable);
		if (priority != null) {
			BlockFilter f = BlockFilter.findBlockFilterAt(h.getLevel(), h.absolutePos(cable));
			h.assertTrue(f != null, "no block filter could be created at the cable connector");
			f.filter.setItem(0, itemFilter(items.toArray(Item[]::new)));
			f.setPriority(priority);
		}
		StorageTerminalBlockEntity te = terminal(h, connector.above());
		InventoryConnectorBlockEntity con = h.getBlockEntity(connector, InventoryConnectorBlockEntity.class);
		InventoryCableConnectorBlockEntity cc = h.getBlockEntity(cable, InventoryCableConnectorBlockEntity.class);
		List<IInventoryAccess> early = new ArrayList<>();
		h.startSequence()
		.thenIdle(95)
		// The terminal only refreshes its list after somebody asked for it
		.thenExecute(() -> te.getStacks())
		.thenIdle(5)
		.thenExecute(() -> {
			h.assertTrue(con.getConnectedConnectors().contains(cc), "the cable connector is not on the network");
			for (Item item : items)h.assertValueEqual(terminalCount(te, item), 5L, "terminal at 100 ticks " + item);
			h.assertValueEqual(con.getNetworkHandler().getInventoryCount(), 3, "members at 100 ticks");
			early.addAll(cc.getConnectedInventories());
			h.assertValueEqual(early.size(), 3, "cable connector members at 100 ticks");
		})
		.thenIdle(195)
		.thenExecute(() -> te.getStacks())
		.thenIdle(5)
		.thenExecute(() -> {
			for (Item item : items)h.assertValueEqual(terminalCount(te, item), 5L, "terminal at 300 ticks " + item);
			h.assertValueEqual(con.getNetworkHandler().getInventoryCount(), 3, "members at 300 ticks");
			List<IInventoryAccess> late = new ArrayList<>(cc.getConnectedInventories());
			h.assertValueEqual(late.size(), 3, "cable connector members at 300 ticks");
			// Members wrapped again and again keep the count: the objects have to stay the same
			for (IInventoryAccess a : late)h.assertTrue(early.stream().anyMatch(b -> b == a), "members were wrapped again");
			h.getLevel().removeBlock(h.absolutePos(chests.get(0)), false);
		})
		.thenIdle(95)
		.thenExecute(() -> te.getStacks())
		.thenIdle(5)
		.thenExecute(() -> {
			h.assertValueEqual(terminalCount(te, items.get(0)), 0L, "broken chest gone from the terminal");
			h.assertValueEqual(con.getNetworkHandler().getInventoryCount(), 2, "members after breaking a chest");
			h.assertValueEqual(cc.getConnectedInventories().size(), 2, "cable connector members after breaking a chest");
		})
		.thenSucceed();
	}

	// Interface on a cable run that has an Inventory Connector (three chests) and a cable connector (one chest)

	public static void interfaceSeesAllChestsCableConnectorFirst(GameTestHelper h) {
		interfaceSeesAllChests(h, true);
	}

	public static void interfaceSeesAllChestsConnectorFirst(GameTestHelper h) {
		interfaceSeesAllChests(h, false);
	}

	/** The network nodes are a HashSet, so which connector comes first depends on the positions: pick a layout with the wanted order. */
	static void interfaceSeesAllChests(GameTestHelper h, boolean cableFirst) {
		for (int[] x : new int[][] {{1, 7}, {7, 1}, {2, 6}, {6, 2}}) {
			BlockPos connector = new BlockPos(x[0], 2, 3), cable = new BlockPos(x[1], 2, 3);
			Set<BlockPos> order = new HashSet<>(List.of(h.absolutePos(connector), h.absolutePos(cable)));
			if (order.iterator().next().equals(h.absolutePos(cable)) == cableFirst) {
				interfaceLayout(h, connector, cable, cableFirst);
				return;
			}
		}
		h.fail(Component.literal("no layout with the wanted node order"));
	}

	static void interfaceLayout(GameTestHelper h, BlockPos connector, BlockPos cable, boolean cableFirst) {
		List<Item> items = List.of(Items.IRON_INGOT, Items.GOLD_INGOT, Items.DIAMOND, Items.EMERALD);
		List<BlockPos> chests = List.of(connector.north(), connector.south(), connector.below(), cable.above());
		for (int i = 0; i < 4; i++)chest(h, chests.get(i), new ItemStack(items.get(i), 5));
		h.setBlock(connector, Content.connector.get());
		terminalAbove(h, connector.above());
		h.setBlock(cable, Content.invCableConnector.get().defaultBlockState().setValue(InventoryCableConnectorBlock.FACING, Direction.UP));
		for (int x = Math.min(connector.getX(), cable.getX()) + 1; x < Math.max(connector.getX(), cable.getX()); x++)place(h, new BlockPos(x, 2, 3), Content.invCable.get());
		BlockPos face = new BlockPos(4, 2, 4);
		place(h, face, Content.invInterface.get());
		refreshShape(h, cable);
		StorageTerminalBlockEntity te = terminal(h, connector.above());
		InventoryInterfaceBlockEntity iface = blockEntity(h, face);
		h.startSequence()
		.thenWaitUntil(() -> {
			for (Item item : items)assertValueEqual(h, terminalCount(te, item), 5L, "terminal " + item);
		})
		// Past the Interface's 20-tick look at its network
		.thenIdle(45)
		.thenExecute(() -> {
			boolean first = InventoryCableNetwork.getNetwork(h.getLevel()).getNetworkNodes(h.absolutePos(face)).stream()
					.filter(p -> h.getLevel().getBlockEntity(p) instanceof IInventoryConnector)
					.findFirst().orElseThrow().equals(h.absolutePos(cable));
			assertTrue(h, first == cableFirst, "layout does not give the wanted node order");
			IInventoryAccess access = iface.getInventoryAccess();
			assertValueEqual(h, access.getSlotCount(), 4 * 27, "slots behind the Interface");
			for (Item item : items) {
				ItemStack got = access.pullMatchingStack(new ItemStack(item), 64);
				assertValueEqual(h, got == null ? 0 : got.getCount(), 5, "Interface offers " + item);
			}
		})
		.thenSucceed();
	}

}
