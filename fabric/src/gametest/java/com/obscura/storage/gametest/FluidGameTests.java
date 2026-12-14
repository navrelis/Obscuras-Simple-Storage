package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link FluidChecks}. */
public class FluidGameTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void connectorJoinsCauldronsThroughTrim(GameTestHelper h) {
		FluidChecks.connectorJoinsCauldronsThroughTrim(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void insertExtractNothingLostWhenFull(GameTestHelper h) {
		FluidChecks.insertExtractNothingLostWhenFull(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void bucketFillAndEmptyThroughTerminal(GameTestHelper h) {
		FluidChecks.bucketFillAndEmptyThroughTerminal(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void xpDepositWithdrawExactLevels(GameTestHelper h) {
		FluidChecks.xpDepositWithdrawExactLevels(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void xpFullNetworkKeepsPlayerXp(GameTestHelper h) {
		FluidChecks.xpFullNetworkKeepsPlayerXp(h);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void removedTankAndUnloadedChunk(GameTestHelper h) {
		FluidChecks.removedTankAndUnloadedChunk(h);
	}
}
