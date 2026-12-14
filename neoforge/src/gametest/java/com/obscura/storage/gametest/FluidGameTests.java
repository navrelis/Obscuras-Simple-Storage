package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link FluidChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class FluidGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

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
