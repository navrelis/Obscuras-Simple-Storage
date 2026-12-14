package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link ExtractorChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class ExtractorGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void extractorTakesFurnaceOutputOnly(GameTestHelper h) {
		ExtractorChecks.extractorTakesFurnaceOutputOnly(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void extractorFilterAndEmptyFilter(GameTestHelper h) {
		ExtractorChecks.extractorFilterAndEmptyFilter(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void extractorRedstoneStopsIt(GameTestHelper h) {
		ExtractorChecks.extractorRedstoneStopsIt(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void extractorFullNetworkLosesNothing(GameTestHelper h) {
		ExtractorChecks.extractorFullNetworkLosesNothing(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 600)
	public void extractorFrontOnNetworkIsNotCycled(GameTestHelper h) {
		ExtractorChecks.extractorFrontOnNetworkIsNotCycled(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void extractorNeverInsertsIntoProxiedFurnace(GameTestHelper h) {
		ExtractorChecks.extractorNeverInsertsIntoProxiedFurnace(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void basicInventoryHopperPlacedByCommandStillWorks(GameTestHelper h) {
		ExtractorChecks.basicInventoryHopperPlacedByCommandStillWorks(h);
	}
}
