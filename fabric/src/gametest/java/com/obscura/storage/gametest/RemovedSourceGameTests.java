package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

/** See {@link RemovedSourceChecks}. */
public class RemovedSourceGameTests {
	@GameTest(maxTicks = 100)
	public void pushAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(maxTicks = 100)
	public void pullAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(maxTicks = 100)
	public void pushAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(maxTicks = 100)
	public void pullAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(maxTicks = 100)
	public void takeAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.takeAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(maxTicks = 100)
	public void insertAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.insertAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(maxTicks = 100)
	public void takeWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.takeWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(maxTicks = 100)
	public void insertWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.insertWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(maxTicks = 100)
	public void networkInsertAfterAHalfWasPutBack(GameTestHelper h) {
		RemovedSourceChecks.networkInsertAfterAHalfWasPutBack(h);
	}

	@GameTest(maxTicks = 100)
	public void unchangedBlocksKeepTheirSlots(GameTestHelper h) {
		RemovedSourceChecks.unchangedBlocksKeepTheirSlots(h);
	}

	@GameTest(maxTicks = 300)
	public void keepStockSlotHoldsAnotherItemAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSlotHoldsAnotherItemAfterTheScan(h);
	}

	@GameTest(maxTicks = 300)
	public void keepStockSourceReplacedAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSourceReplacedAfterTheScan(h);
	}
}
