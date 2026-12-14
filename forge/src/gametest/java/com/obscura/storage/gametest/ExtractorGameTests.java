package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link ExtractorChecks}. */
@GameTestNamespace(StorageMod.modid)
public class ExtractorGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void extractorTakesFurnaceOutputOnly(GameTestHelper h) {
		ExtractorChecks.extractorTakesFurnaceOutputOnly(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void extractorFilterAndEmptyFilter(GameTestHelper h) {
		ExtractorChecks.extractorFilterAndEmptyFilter(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void extractorRedstoneStopsIt(GameTestHelper h) {
		ExtractorChecks.extractorRedstoneStopsIt(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void extractorFullNetworkLosesNothing(GameTestHelper h) {
		ExtractorChecks.extractorFullNetworkLosesNothing(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 600)
	public void extractorFrontOnNetworkIsNotCycled(GameTestHelper h) {
		ExtractorChecks.extractorFrontOnNetworkIsNotCycled(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void extractorNeverInsertsIntoProxiedFurnace(GameTestHelper h) {
		ExtractorChecks.extractorNeverInsertsIntoProxiedFurnace(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void basicInventoryHopperPlacedByCommandStillWorks(GameTestHelper h) {
		ExtractorChecks.basicInventoryHopperPlacedByCommandStillWorks(h);
	}
}
