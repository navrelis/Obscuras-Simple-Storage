package com.obscura.storage.gametest;

import static com.obscura.storage.gametest.GameTestUtil.*;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import com.obscura.storage.StorageMod;

/** See {@link RemovedSourceChecks}. */
@GameTestHolder(StorageMod.modid)
@PrefixGameTestTemplate(false)
public class RemovedSourceGameTests {
	private static final String EMPTY_STRUCTURE = GameTestUtil.EMPTY_STRUCTURE;

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pushAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullAfterConnectorThenBoxRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterConnectorThenBoxRemoved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pushAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pushAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void pullAfterBoxThenConnectorRemoved(GameTestHelper h) {
		RemovedSourceChecks.pullAfterBoxThenConnectorRemoved(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.takeAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertAfterHalfTheDoubleChestChanged(GameTestHelper h) {
		RemovedSourceChecks.insertAfterHalfTheDoubleChestChanged(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void takeWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.takeWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void insertWithASlotFoundBeforeTheHalfChanged(GameTestHelper h) {
		RemovedSourceChecks.insertWithASlotFoundBeforeTheHalfChanged(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void networkInsertAfterAHalfWasPutBack(GameTestHelper h) {
		RemovedSourceChecks.networkInsertAfterAHalfWasPutBack(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
	public void unchangedBlocksKeepTheirSlots(GameTestHelper h) {
		RemovedSourceChecks.unchangedBlocksKeepTheirSlots(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockSlotHoldsAnotherItemAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSlotHoldsAnotherItemAfterTheScan(h);
	}

	@GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
	public void keepStockSourceReplacedAfterTheScan(GameTestHelper h) {
		RemovedSourceChecks.keepStockSourceReplacedAfterTheScan(h);
	}
}
