package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

import com.obscura.storage.inventory.PlatformMultiInventoryAccess;

/** Inventories in chunks that are in memory but whose changes are not saved, see {@link EdgeChunkChecks}. */
public class EdgeChunkGameTests implements FabricGameTest {
	private static int slots(PlatformMultiInventoryAccess net) {
		int n = 0;
		for (StorageView<ItemVariant> v : net)n++;
		return n;
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void singleChest(GameTestHelper h) {
		EdgeChunkChecks.single(h, 0, Blocks.CHEST);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void singleBarrel(GameTestHelper h) {
		EdgeChunkChecks.single(h, 9, Blocks.BARREL);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void doubleFromFullHalf(GameTestHelper h) {
		EdgeChunkChecks.doubleFromFullHalf(h, 1);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void doubleFromEdgeHalf(GameTestHelper h) {
		EdgeChunkChecks.doubleFromEdgeHalf(h, 2);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void keptSlots(GameTestHelper h) {
		EdgeChunkChecks.keptSlots(h, 3, false);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void keptFilteredSlots(GameTestHelper h) {
		EdgeChunkChecks.keptSlots(h, 4, true);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void singleComesBack(GameTestHelper h) {
		EdgeChunkChecks.singleComesBack(h, 5, EdgeChunkGameTests::slots);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void doubleComesBack(GameTestHelper h) {
		EdgeChunkChecks.doubleComesBack(h, 6, EdgeChunkGameTests::slots);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void network(GameTestHelper h) {
		EdgeChunkChecks.network(h, 7);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 1200, batch = "edge_chunks")
	public void networkComesBack(GameTestHelper h) {
		EdgeChunkChecks.networkComesBack(h, 8);
	}
}
