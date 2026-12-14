package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link HighlightNetworkChecks}. */
public class HighlightNetworkGameTests {
	@GameTest(maxTicks = 400)
	public void locateAllFindsEveryInventory(GameTestHelper h) {
		HighlightNetworkChecks.locateAllFindsEveryInventory(h);
	}

	@GameTest(maxTicks = 400)
	public void locateAllIncludesFluidOnlyStorage(GameTestHelper h) {
		HighlightNetworkChecks.locateAllIncludesFluidOnlyStorage(h);
	}

	@GameTest(maxTicks = 200)
	public void locateAllWithoutInventories(GameTestHelper h) {
		HighlightNetworkChecks.locateAllWithoutInventories(h);
	}

	@GameTest(maxTicks = 400)
	public void highlightRequestResolvesNetwork(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestResolvesNetwork(h);
	}

	@GameTest(maxTicks = 400)
	public void highlightRequestChecksReach(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestChecksReach(h);
	}

	@GameTest(maxTicks = 400)
	public void highlightRequestUsesWirelessTerminal(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestUsesWirelessTerminal(h);
	}

	@GameTest(maxTicks = 400)
	public void highlightRequestGuards(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestGuards(h);
	}

	@GameTest(maxTicks = 400)
	public void terminalMessageHighlightsNetwork(GameTestHelper h) {
		HighlightNetworkChecks.terminalMessageHighlightsNetwork(h);
	}

	@GameTest(maxTicks = 100)
	public void locateResultPacketLimits(GameTestHelper h) {
		HighlightNetworkChecks.locateResultPacketLimits(h);
	}
}
