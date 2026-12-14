package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link HighlightNetworkChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class HighlightNetworkGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void locateAllFindsEveryInventory(GameTestHelper h) {
		HighlightNetworkChecks.locateAllFindsEveryInventory(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void locateAllIncludesFluidOnlyStorage(GameTestHelper h) {
		HighlightNetworkChecks.locateAllIncludesFluidOnlyStorage(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
	public void locateAllWithoutInventories(GameTestHelper h) {
		HighlightNetworkChecks.locateAllWithoutInventories(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void highlightRequestResolvesNetwork(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestResolvesNetwork(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void highlightRequestChecksReach(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestChecksReach(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void highlightRequestUsesWirelessTerminal(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestUsesWirelessTerminal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void highlightRequestGuards(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestGuards(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
	public void terminalMessageHighlightsNetwork(GameTestHelper h) {
		HighlightNetworkChecks.terminalMessageHighlightsNetwork(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void locateResultPacketLimits(GameTestHelper h) {
		HighlightNetworkChecks.locateResultPacketLimits(h);
	}
}
