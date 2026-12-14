package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link ExtractorChecks}. */
public class ExtractorGameTests {
	@GameTest(maxTicks = 300)
	public void extractorTakesFurnaceOutputOnly(GameTestHelper h) {
		ExtractorChecks.extractorTakesFurnaceOutputOnly(h);
	}

	@GameTest(maxTicks = 300)
	public void extractorFilterAndEmptyFilter(GameTestHelper h) {
		ExtractorChecks.extractorFilterAndEmptyFilter(h);
	}

	@GameTest(maxTicks = 300)
	public void extractorRedstoneStopsIt(GameTestHelper h) {
		ExtractorChecks.extractorRedstoneStopsIt(h);
	}

	@GameTest(maxTicks = 400)
	public void extractorFullNetworkLosesNothing(GameTestHelper h) {
		ExtractorChecks.extractorFullNetworkLosesNothing(h);
	}

	@GameTest(maxTicks = 600)
	public void extractorFrontOnNetworkIsNotCycled(GameTestHelper h) {
		ExtractorChecks.extractorFrontOnNetworkIsNotCycled(h);
	}

	@GameTest(maxTicks = 400)
	public void extractorNeverInsertsIntoProxiedFurnace(GameTestHelper h) {
		ExtractorChecks.extractorNeverInsertsIntoProxiedFurnace(h);
	}

	@GameTest(maxTicks = 300)
	public void basicInventoryHopperPlacedByCommandStillWorks(GameTestHelper h) {
		ExtractorChecks.basicInventoryHopperPlacedByCommandStillWorks(h);
	}
}
