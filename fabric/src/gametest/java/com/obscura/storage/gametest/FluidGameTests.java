package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FluidChecks}. */
public class FluidGameTests {
	@GameTest(maxTicks = 100)
	public void connectorJoinsCauldronsThroughTrim(GameTestHelper h) {
		FluidChecks.connectorJoinsCauldronsThroughTrim(h);
	}

	@GameTest(maxTicks = 100)
	public void insertExtractNothingLostWhenFull(GameTestHelper h) {
		FluidChecks.insertExtractNothingLostWhenFull(h);
	}

	@GameTest(maxTicks = 100)
	public void bucketFillAndEmptyThroughTerminal(GameTestHelper h) {
		FluidChecks.bucketFillAndEmptyThroughTerminal(h);
	}

	@GameTest(maxTicks = 100)
	public void xpDepositWithdrawExactLevels(GameTestHelper h) {
		FluidChecks.xpDepositWithdrawExactLevels(h);
	}

	@GameTest(maxTicks = 100)
	public void xpFullNetworkKeepsPlayerXp(GameTestHelper h) {
		FluidChecks.xpFullNetworkKeepsPlayerXp(h);
	}

	@GameTest(maxTicks = 100)
	public void removedTankAndUnloadedChunk(GameTestHelper h) {
		FluidChecks.removedTankAndUnloadedChunk(h);
	}
}
