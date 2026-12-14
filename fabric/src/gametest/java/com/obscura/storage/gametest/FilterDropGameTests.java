package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FilterDropChecks}. */
public class FilterDropGameTests {
	@GameTest(maxTicks = 100)
	public void hopperFilterSwap(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwap(h);
	}

	@GameTest(maxTicks = 100)
	public void hopperFilterSwapWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwapWithoutBlockDrops(h);
	}

	@GameTest(maxTicks = 100)
	public void configuredFilterRemoved(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemoved(h);
	}

	@GameTest(maxTicks = 100)
	public void configuredFilterRemovedWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemovedWithoutBlockDrops(h);
	}

	@GameTest(maxTicks = 100)
	public void playerBreaksAFilteredBlock(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlock(h);
	}

	@GameTest(maxTicks = 100)
	public void playerBreaksAFilteredBlockWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlockWithoutBlockDrops(h);
	}
}
