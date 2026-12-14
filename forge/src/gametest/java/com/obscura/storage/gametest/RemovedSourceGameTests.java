package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraftforge.gametest.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestNamespace;

import com.obscura.storage.StorageMod;

/** See {@link RemovedSourceChecks}. */
@GameTestNamespace(StorageMod.modid)
public class RemovedSourceGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pushAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pullAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pushAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void pullAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void takeAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.takeAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void insertAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.insertAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void takeWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.takeWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void insertWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.insertWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void networkInsertAfterAHalfWasPutBack(GameTestHelper h) {
		RemovedSourceChecks.networkInsertAfterAHalfWasPutBack(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 100)
	public void unchangedBlocksKeepTheirSlots(GameTestHelper h) {
		RemovedSourceChecks.unchangedBlocksKeepTheirSlots(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void keepStockSlotHoldsAnotherItemAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSlotHoldsAnotherItemAfterTheScan(h);
	}

	@GameTest(structure = EMPTY_STRUCTURE, maxTicks = 300)
	public void keepStockSourceReplacedAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSourceReplacedAfterTheScan(h);
	}
}
