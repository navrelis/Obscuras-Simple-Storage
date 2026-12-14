package com.obscura.storage.gametest;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

/** Inventories in chunks that are in memory but whose changes are not saved, see {@link EdgeChunkChecks}. */
// 24000 ticks: chunks and entities load on other threads, and the GameTest server ticks without sleeping
public class EdgeChunkGameTests {
	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void singleChest(GameTestHelper h) {
		EdgeChunkChecks.single(h, 0, Blocks.CHEST);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void singleBarrel(GameTestHelper h) {
		EdgeChunkChecks.single(h, 9, Blocks.BARREL);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void doubleFromFullHalf(GameTestHelper h) {
		EdgeChunkChecks.doubleFromFullHalf(h, 1);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void doubleFromEdgeHalf(GameTestHelper h) {
		EdgeChunkChecks.doubleFromEdgeHalf(h, 2);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void keptSlots(GameTestHelper h) {
		EdgeChunkChecks.keptSlots(h, 3, false);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void keptFilteredSlots(GameTestHelper h) {
		EdgeChunkChecks.keptSlots(h, 4, true);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void singleComesBack(GameTestHelper h) {
		EdgeChunkChecks.singleComesBack(h, 5, GameTestUtil::slotCount);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void doubleComesBack(GameTestHelper h) {
		EdgeChunkChecks.doubleComesBack(h, 6, GameTestUtil::slotCount);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void network(GameTestHelper h) {
		EdgeChunkChecks.network(h, 7);
	}

	@GameTest(maxTicks = 24000, environment = "simple_storage_remastered_gametest:edge_chunks")
	public void networkComesBack(GameTestHelper h) {
		EdgeChunkChecks.networkComesBack(h, 8);
	}
}
