package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link FilterDropChecks}. */
@GameTestNamespace(StorageMod.modid)
public class FilterDropGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE)
	public void hopperFilterSwap(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwap(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void hopperFilterSwapWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.hopperFilterSwapWithoutBlockDrops(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void configuredFilterRemoved(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemoved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void configuredFilterRemovedWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.configuredFilterRemovedWithoutBlockDrops(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlock(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlock(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void playerBreaksAFilteredBlockWithoutBlockDrops(GameTestHelper h) {
		FilterDropChecks.playerBreaksAFilteredBlockWithoutBlockDrops(h);
	}
}
