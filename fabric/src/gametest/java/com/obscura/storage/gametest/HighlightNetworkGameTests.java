package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link HighlightNetworkChecks}. */
public class HighlightNetworkGameTests implements FabricGameTest {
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
