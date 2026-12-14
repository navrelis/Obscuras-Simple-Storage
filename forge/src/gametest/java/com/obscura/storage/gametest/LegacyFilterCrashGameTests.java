package com.obscura.storage.gametest;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** Filters of a world upgraded from 1.20.1: never lost, never twice, see {@link LegacyFilterCrashChecks}. */
// 24000 ticks: chunks and entities load on other threads, and the GameTest server ticks without sleeping
@GameTestNamespace(StorageMod.modid)
public class LegacyFilterCrashGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_onlyread")
	public void onlyRead(GameTestHelper h) {
		LegacyFilterCrashChecks.onlyRead(h, 0);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_onlyreadthenrestart")
	public void onlyReadThenRestart(GameTestHelper h) {
		LegacyFilterCrashChecks.onlyReadThenRestart(h, 1);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_chunksavefailed")
	public void chunkSaveFailed(GameTestHelper h) {
		LegacyFilterCrashChecks.chunkSaveFailed(h, 2);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_crashbeforechunksave")
	public void crashBeforeChunkSave(GameTestHelper h) {
		LegacyFilterCrashChecks.crashBeforeChunkSave(h, 3);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_blockentitymissing")
	public void blockEntityMissing(GameTestHelper h) {
		LegacyFilterCrashChecks.blockEntityMissing(h, 4);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_itemunreadable")
	public void itemUnreadable(GameTestHelper h) {
		LegacyFilterCrashChecks.itemUnreadable(h, 5);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_crashafterchunksave")
	public void crashAfterChunkSave(GameTestHelper h) {
		LegacyFilterCrashChecks.crashAfterChunkSave(h, 6);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_twofiltersinonechunk")
	public void twoFiltersInOneChunk(GameTestHelper h) {
		LegacyFilterCrashChecks.twoFiltersInOneChunk(h, 7);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_fileunreadable")
	public void fileUnreadable(GameTestHelper h) {
		LegacyFilterCrashChecks.fileUnreadable(h, 8);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_secondload")
	public void secondLoad(GameTestHelper h) {
		LegacyFilterCrashChecks.secondLoad(h, 9);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_cleanrestarts")
	public void cleanRestarts(GameTestHelper h) {
		LegacyFilterCrashChecks.cleanRestarts(h, 10);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 24000, environment = "legacy_filters_savedonlyinmemory")
	public void savedOnlyInMemory(GameTestHelper h) {
		LegacyFilterCrashChecks.savedOnlyInMemory(h, 11);
	}
}
