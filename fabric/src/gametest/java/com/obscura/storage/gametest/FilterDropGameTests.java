package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FilterDropChecks}. */
public class FilterDropGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void hopperFilterSwap(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwap(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hopperFilterSwapWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwapWithoutBlockDrops(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void configuredFilterRemoved(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemoved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void configuredFilterRemovedWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemovedWithoutBlockDrops(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlock(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlock(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlockWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlockWithoutBlockDrops(h);
	}
}
