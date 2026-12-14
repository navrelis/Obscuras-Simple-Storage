package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link HighlightNetworkChecks}. */
@GameTestNamespace(StorageMod.modid)
public class HighlightNetworkGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void locateAllFindsEveryInventory(GameTestHelper h) {
		HighlightNetworkChecks.locateAllFindsEveryInventory(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void locateAllIncludesFluidOnlyStorage(GameTestHelper h) {
		HighlightNetworkChecks.locateAllIncludesFluidOnlyStorage(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 200)
	public void locateAllWithoutInventories(GameTestHelper h) {
		HighlightNetworkChecks.locateAllWithoutInventories(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void highlightRequestResolvesNetwork(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestResolvesNetwork(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void highlightRequestChecksReach(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestChecksReach(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void highlightRequestUsesWirelessTerminal(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestUsesWirelessTerminal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void highlightRequestGuards(GameTestHelper h) {
		HighlightNetworkChecks.highlightRequestGuards(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 400)
	public void terminalMessageHighlightsNetwork(GameTestHelper h) {
		HighlightNetworkChecks.terminalMessageHighlightsNetwork(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void locateResultPacketLimits(GameTestHelper h) {
		HighlightNetworkChecks.locateResultPacketLimits(h);
	}
}
