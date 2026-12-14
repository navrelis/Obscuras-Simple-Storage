package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link FilterDropChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FilterDropGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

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
