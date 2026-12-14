package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link FluidChecks}. */
@GameTestNamespace(StorageMod.modid)
public class FluidGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE)
	public void connectorJoinsCauldronsThroughTrim(GameTestHelper h) {
		FluidChecks.connectorJoinsCauldronsThroughTrim(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void insertExtractNothingLostWhenFull(GameTestHelper h) {
		FluidChecks.insertExtractNothingLostWhenFull(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void bucketFillAndEmptyThroughTerminal(GameTestHelper h) {
		FluidChecks.bucketFillAndEmptyThroughTerminal(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void xpDepositWithdrawExactLevels(GameTestHelper h) {
		FluidChecks.xpDepositWithdrawExactLevels(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void xpFullNetworkKeepsPlayerXp(GameTestHelper h) {
		FluidChecks.xpFullNetworkKeepsPlayerXp(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE)
	public void removedTankAndUnloadedChunk(GameTestHelper h) {
		FluidChecks.removedTankAndUnloadedChunk(h);
	}
}
